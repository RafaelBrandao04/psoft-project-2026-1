package pt.psoft.g1.psoftg1.readermanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.readermanagement.model.GenreConsolidationAudit;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.GenreConsolidationAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.shared.services.Page;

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
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    @Value("${minimumReaderAge:12}")
    private int minimumReaderAge = 12;

    @Override
    @Transactional
    public ReaderDetails create(CreateReaderRequest request, String photoURI) {
        if (readerRepo.findByUsername(request.getUsername()).isPresent()) {
            throw new ConflictException("Reader with username already exists: " + request.getUsername());
        }

        int currentYear = LocalDate.now().getYear();
        int count = readerRepo.countByYearPrefix(currentYear + "/");

        ReaderDetails rd = new ReaderDetails(
                count + 1,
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

        ReaderDetails saved = readerRepo.save(rd);

        outboxWriter.enqueue(
                "Reader",
                saved.getReaderNumber(),
                "ReaderRegistered",
                rabbitmqProperties.getRoutingKeys().getReaderRegistered(),
                null,
                buildReaderProjectionPayload(saved));

        return saved;
    }

    @Override
    @Transactional
    public ReaderDetails updateByUsername(String username, UpdateReaderRequest request, long desiredVersion, String photoURI) {
        ReaderDetails readerDetails = readerRepo.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Cannot find reader with username: " + username));

        readerDetails.applyPatch(desiredVersion, request, photoURI, request.getInterestList(), minimumReaderAge);
        ReaderDetails saved = readerRepo.save(readerDetails);

        outboxWriter.enqueue(
                "Reader",
                saved.getReaderNumber(),
                "ReaderUpdated",
                rabbitmqProperties.getRoutingKeys().getReaderUpdated(),
                null,
                buildReaderProjectionPayload(saved));

        return saved;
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
    public void syncUserIdentity(String username, String fullName) {
        readerRepo.findByUsername(username).ifPresent(reader -> {
            reader.syncIdentity(fullName);
            ReaderDetails saved = readerRepo.save(reader);
            outboxWriter.enqueue(
                    "Reader",
                    saved.getReaderNumber(),
                    "ReaderUpdated",
                    rabbitmqProperties.getRoutingKeys().getReaderUpdated(),
                    null,
                    buildReaderProjectionPayload(saved));
        });
    }

    @Override
    @Transactional
    public int consolidateGenreInterests(UUID sagaId, String sourceGenre, String targetGenre) {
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
            readerRepo.save(reader);
        }
        return changed;
    }

    private Map<String, Object> buildReaderProjectionPayload(ReaderDetails reader) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("readerNumber", reader.getReaderNumber());
        payload.put("username", reader.getUsername());
        payload.put("fullName", reader.getFullName());
        payload.put("membershipStatus", reader.getMembershipStatus().name());
        payload.put("blockedForLending", reader.isBlockedForLending());
        return payload;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
