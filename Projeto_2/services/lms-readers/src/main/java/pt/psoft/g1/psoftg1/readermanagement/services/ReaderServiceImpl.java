package pt.psoft.g1.psoftg1.readermanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.readermanagement.model.GenreConsolidationAudit;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.GenreConsolidationAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderNumberAllocator;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.shared.services.Page;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReaderServiceImpl implements ReaderService {

    private final ReaderRepository readerRepo;
    private final GenreConsolidationAuditRepository auditRepo;
    private final ReaderLendingService readerLendingService;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;
    private final ReaderNumberAllocator readerNumberAllocator;
    private final ReaderAccountClient accountClient;
    private final TransactionTemplate transactionTemplate;

    @Value("${minimumReaderAge:12}")
    private int minimumReaderAge = 12;

    /**
     * The account is created over HTTP with no database transaction open. Everything that can be refused locally is
     * checked before that call, so a refused registration leaves no account behind.
     */
    @Override
    public ReaderDetails create(CreateReaderRequest request, String photoURI) {
        requireNewReader(request);
        ReaderDetails validated = newReader(1, request, photoURI);
        accountClient.registerReader(validated.getUsername(), request.getPassword(), validated.getFullName());
        return createForExistingAccount(request, photoURI);
    }

    @Override
    public ReaderDetails createForExistingAccount(CreateReaderRequest request, String photoURI) {
        return transactionTemplate.execute(status -> {
            requireNewReader(request);
            int number = readerNumberAllocator.nextFor(LocalDate.now().getYear());
            ReaderDetails saved = readerRepo.saveAndFlush(newReader(number, request, photoURI));
            enqueueReaderEvent(saved, "ReaderRegistered", rabbitmqProperties.getRoutingKeys().getReaderRegistered());
            return saved;
        });
    }

    private void requireNewReader(CreateReaderRequest request) {
        if (readerRepo.findByUsername(request.getUsername().trim()).isPresent()) {
            throw new ConflictException("Reader with username already exists: " + request.getUsername());
        }
    }

    private ReaderDetails newReader(int number, CreateReaderRequest request, String photoURI) {
        return new ReaderDetails(
                number,
                request.getUsername(),
                request.getFullName(),
                request.getBirthDate(),
                request.getPhoneNumber(),
                request.getGdpr(),
                request.getMarketing(),
                request.getThirdParty(),
                photoURI,
                request.getInterestList(),
                minimumReaderAge);
    }

    @Override
    public ReaderDetails updateByUsername(String username, UpdateReaderRequest request, long desiredVersion,
            String photoURI, String accessToken) {
        ReaderDetails current = readerRepo.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Cannot find reader with username: " + username));
        UUID readerId = current.getId();
        String newUsername = changedValue(request.getUsername(), current.getUsername());
        String newFullName = changedValue(request.getFullName(), current.getFullName());
        String newPassword = changedValue(request.getPassword(), null);

        // Rehearsal on the detached copy: a patch that is refused here must not reach the account.
        current.applyPatch(desiredVersion, request, photoURI, request.getInterestList(), minimumReaderAge);
        if (newUsername != null || newFullName != null || newPassword != null) {
            accountClient.updateOwnAccount(accessToken, newUsername, newPassword, newFullName);
        }

        return transactionTemplate.execute(status -> {
            ReaderDetails reader = readerRepo.findById(readerId)
                    .orElseThrow(() -> new NotFoundException("Cannot find reader with username: " + username));
            reader.applyPatch(desiredVersion, request, photoURI, request.getInterestList(), minimumReaderAge);
            ReaderDetails saved = readerRepo.saveAndFlush(reader);
            enqueueReaderEvent(saved, "ReaderUpdated", rabbitmqProperties.getRoutingKeys().getReaderUpdated());
            return saved;
        });
    }

    private static String changedValue(String requested, String current) {
        return requested == null || requested.isBlank() || requested.trim().equals(current) ? null : requested.trim();
    }

    @Override
    public Optional<ReaderDetails> findByReaderNumber(String readerNumber) {
        return readerRepo.findByReaderNumber(readerNumber);
    }

    @Override
    public List<ReaderDetails> findByPhoneNumber(String phoneNumber) {
        return readerRepo.findByPhoneNumber(phoneNumber);
    }

    @Override
    public Optional<ReaderDetails> findByUsername(String username) {
        return readerRepo.findByUsername(username);
    }

    @Override
    public List<ReaderDetails> findByFullNameContaining(String name) {
        return readerRepo.findByFullNameContainingIgnoreCase(name);
    }

    @Override
    public List<ReaderDetails> findAll() {
        return readerRepo.findAll();
    }

    @Override
    @Transactional
    public Optional<ReaderDetails> removeReaderPhoto(String readerNumber, long desiredVersion) {
        ReaderDetails readerDetails = readerRepo.findByReaderNumber(readerNumber)
                .orElseThrow(() -> new NotFoundException("Cannot find reader: " + readerNumber));
        readerDetails.removePhoto(desiredVersion);
        return Optional.of(readerRepo.save(readerDetails));
    }

    @Override
    public List<ReaderDetails> searchReaders(Page page, SearchReadersQuery query) {
        Page effectivePage = page != null ? page : new Page(1, 10);
        SearchReadersQuery effectiveQuery = query != null ? query : new SearchReadersQuery("", "", "");

        String nameFilter = normalize(effectiveQuery.getName());
        String emailFilter = normalize(effectiveQuery.getEmail());
        String phoneFilter = normalize(effectiveQuery.getPhoneNumber());

        List<ReaderDetails> filtered = readerRepo.findAll().stream()
                .filter(r -> nameFilter.isEmpty() || r.getFullName().toLowerCase(Locale.ROOT).contains(nameFilter))
                .filter(r -> emailFilter.isEmpty() || r.getUsername().toLowerCase(Locale.ROOT).contains(emailFilter))
                .filter(r -> phoneFilter.isEmpty() || (r.getPhoneNumber() != null && r.getPhoneNumber().contains(phoneFilter)))
                .toList();

        if (filtered.isEmpty()) {
            throw new NotFoundException("No results match the search query");
        }

        int fromIndex = Math.max(0, (effectivePage.getNumber() - 1) * effectivePage.getLimit());
        if (fromIndex >= filtered.size()) {
            throw new NotFoundException("No results match the search query");
        }
        int toIndex = Math.min(filtered.size(), fromIndex + effectivePage.getLimit());
        return filtered.subList(fromIndex, toIndex);
    }

    @Override
    @Transactional
    public void syncUserIdentity(String username, String previousUsername, String fullName, Instant occurredAt) {
        Optional<ReaderDetails> found = readerRepo.findByUsername(username);
        if (found.isEmpty() && previousUsername != null && !previousUsername.isBlank()) {
            found = readerRepo.findByUsername(previousUsername);
        }
        found.ifPresent(reader -> {
            boolean changed = reader.syncIdentity(username, fullName, occurredAt);
            ReaderDetails saved = readerRepo.saveAndFlush(reader);
            if (changed) {
                enqueueReaderEvent(saved, "ReaderUpdated", rabbitmqProperties.getRoutingKeys().getReaderUpdated());
            }
        });
    }

    @Override
    @Transactional
    public int consolidateGenreInterests(UUID sagaId, String sourceGenre, String targetGenre) {
        readerLendingService.consolidateGenre(sagaId, sourceGenre, targetGenre);
        List<ReaderDetails> affected = readerRepo.findByInterestIgnoreCase(sourceGenre);
        int updatedCount = 0;

        for (ReaderDetails reader : affected) {
            boolean targetAlreadyPresent = reader.hasInterest(targetGenre);
            if (reader.consolidateInterestGenre(sourceGenre, targetGenre)) {
                readerRepo.save(reader);
                auditRepo.save(new GenreConsolidationAudit(
                        sagaId, reader.getId(), sourceGenre, targetGenre, targetAlreadyPresent));
                updatedCount++;
            }
        }
        return updatedCount;
    }

    @Override
    @Transactional
    public int revertGenreConsolidation(UUID sagaId) {
        readerLendingService.revertGenreConsolidation(sagaId);
        List<GenreConsolidationAudit> audits = auditRepo.findBySagaIdAndCompensatedFalse(sagaId);
        int revertedCount = 0;

        for (GenreConsolidationAudit audit : audits) {
            readerRepo.findById(audit.getReaderId()).ifPresent(reader -> {
                reader.revertInterestGenre(audit.getSourceGenre(), audit.getTargetGenre(), audit.isTargetAlreadyPresent());
                readerRepo.save(reader);
            });
            audit.markCompensated();
            auditRepo.save(audit);
            revertedCount++;
        }
        return revertedCount;
    }

    @Override
    @Transactional
    public boolean blockReaderForLoss(UUID sagaId, String readerNumber, String reason) {
        ReaderDetails reader = readerRepo.findByReaderNumber(readerNumber)
                .orElseThrow(() -> new NotFoundException("Reader not found: " + readerNumber));
        boolean changed = reader.blockForLending(sagaId, reason);
        if (changed) {
            readerRepo.save(reader);
        }
        return changed;
    }

    @Override
    @Transactional
    public boolean unblockReaderForLossCompensation(UUID sagaId, String readerNumber) {
        Optional<ReaderDetails> opt = readerRepo.findByReaderNumber(readerNumber);
        if (opt.isEmpty()) {
            return false;
        }
        ReaderDetails reader = opt.get();
        boolean changed = reader.unblockIfBlockedBySaga(sagaId);
        if (changed) {
            // lms-lendings may have copied blockedForLending=true from an event published while the Saga was open
            enqueueReaderEvent(readerRepo.saveAndFlush(reader), "ReaderUpdated",
                    rabbitmqProperties.getRoutingKeys().getReaderUpdated());
        }
        return changed;
    }

    private void enqueueReaderEvent(ReaderDetails reader, String eventType, String routingKey) {
        outboxWriter.enqueue("Reader", reader.getReaderNumber(), eventType, routingKey, null,
                buildReaderProjectionPayload(reader));
    }

    /** The reader must be flushed: consumers use the version to ignore the events that arrive out of order. */
    static Map<String, Object> buildReaderProjectionPayload(ReaderDetails reader) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("readerNumber", reader.getReaderNumber());
        payload.put("username", reader.getUsername());
        payload.put("fullName", reader.getFullName());
        payload.put("membershipStatus", reader.getMembershipStatus().name());
        payload.put("blockedForLending", reader.isBlockedForLending());
        payload.put("interests", List.copyOf(reader.getInterestList()));
        payload.put("version", reader.getVersion());
        return payload;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
