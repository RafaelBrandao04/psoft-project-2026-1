package pt.psoft.g1.psoftg1.lendingmanagement.services;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumber;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingRequestContext;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.replicas.model.BookCopyReplica;
import pt.psoft.g1.psoftg1.replicas.model.BookReplica;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.BookCopyReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;
import pt.psoft.g1.psoftg1.shared.api.Page;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Lending use cases (P1 API, now in its own service). Everything a lending needs is local: the lendings, and the
 * replicas of readers, books and copies kept up to date by events. A lending therefore never waits for another
 * service (ASR-AVAIL, ASR-PERF), and its event is written to the outbox in the same transaction (no dual write).
 *
 * <p>Concurrency between replicas of this service: the reader row is locked for creating and renewing, so the limit of
 * simultaneous lendings holds; the book row is locked for creating, so two lendings never take the same copy; the
 * lending itself is protected by its version (If-Match, 409 on conflict).
 */
@Service
@RequiredArgsConstructor
public class LendingService {

    private final LendingRepository lendingRepository;
    private final ReaderReplicaRepository readerRepository;
    private final BookReplicaRepository bookRepository;
    private final BookCopyReplicaRepository copyRepository;
    private final LendingNumberAllocator numberAllocator;
    private final LendingPolicyService policyService;
    private final LendingEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    public Lending create(CreateLendingRequest request) {
        LocalDate today = today();
        ReaderReplica reader = readerRepository.findForUpdate(request.getReaderNumber())
                .orElseThrow(() -> new NotFoundException("Reader not found: " + request.getReaderNumber()));
        String refusal = reader.lendingRefusal();
        if (refusal != null) {
            throw new LendingForbiddenException(refusal);
        }
        BookReplica book = bookRepository.findForUpdate(request.getIsbn())
                .orElseThrow(() -> new NotFoundException("Book not found: " + request.getIsbn()));

        List<Lending> readerLendings = lendingRepository.findByReaderNumber(reader.getReaderNumber());
        List<Lending> active = active(readerLendings);
        if (active.stream().anyMatch(Lending::isLossPending)) {
            throw new LendingForbiddenException("Reader " + reader.getReaderNumber()
                    + " has a reported loss still being processed");
        }
        LendingPolicy policy = policyService.current().resolve(context(reader, book.getGenre()), readerLendings,
                today);
        policy.validateCanLend(active, today);

        String copyId = chooseCopy(book.getIsbn(), request.getCopyId());
        LendingNumber number = numberAllocator.next(today.getYear());
        Lending lending = Lending.start(number, reader.getReaderNumber(), book.getIsbn(), copyId, book.getTitle(),
                book.getGenre(), today, policy.lendingPeriodInDays(active), policy.getFineValuePerDayInCents(),
                policy.getName());
        Lending saved = lendingRepository.save(lending);
        eventPublisher.lendingCreated(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<Lending> findByLendingNumber(String lendingNumber) {
        return lendingRepository.findByLendingNumber(LendingNumber.parse(lendingNumber).toString());
    }

    @Transactional(readOnly = true)
    public Optional<String> readerNumberOfUsername(String username) {
        return readerRepository.findByUsername(username).map(ReaderReplica::getReaderNumber);
    }

    @Transactional
    public Lending setReturned(String lendingNumber, SetLendingReturnedRequest request, long desiredVersion) {
        Lending lending = get(lendingNumber);
        lending.markReturned(desiredVersion, request == null ? null : request.getCommentary(), today());
        Lending saved = lendingRepository.save(lending);
        eventPublisher.lendingReturned(saved);
        return saved;
    }

    /** Section 3.4: the policy that applies now is asked again, and it decides whether and for how long to renew. */
    @Transactional
    public Lending renew(String lendingNumber, long desiredVersion) {
        LocalDate today = today();
        Lending lending = get(lendingNumber);
        ReaderReplica reader = readerRepository.findForUpdate(lending.getReaderNumber()).orElse(null);
        List<Lending> readerLendings = lendingRepository.findByReaderNumber(lending.getReaderNumber());
        List<Lending> active = active(readerLendings);
        LendingPolicy policy = policyService.current().resolve(context(reader, lending.getGenre()), readerLendings,
                today);
        policy.validateCanRenew(lending, active, today);
        lending.renew(policy.renewalPeriodInDays(lending, active), desiredVersion, today);
        Lending saved = lendingRepository.save(lending);
        eventPublisher.lendingRenewed(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Lending> getOverdue(Page page) {
        Page p = page != null ? page : new Page();
        return lendingRepository.findOverdue(today(), p.toPageable());
    }

    @Transactional(readOnly = true)
    public Double getAverageDuration() {
        Double average = lendingRepository.getAverageDuration();
        return average != null ? average : 0.0;
    }

    @Transactional(readOnly = true)
    public List<Lending> search(Page page, SearchLendingQuery query) {
        Page p = page != null ? page : new Page();
        SearchLendingQuery q = query != null ? query : new SearchLendingQuery();
        LocalDate startDate = parseDate(q.getStartDate());
        LocalDate endDate = parseDate(q.getEndDate());
        Specification<Lending> spec = (root, cq, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (q.getReaderNumber() != null && !q.getReaderNumber().isBlank()) {
                where.add(cb.equal(root.get("readerNumber"), q.getReaderNumber()));
            }
            if (q.getIsbn() != null && !q.getIsbn().isBlank()) {
                where.add(cb.equal(root.get("isbn"), q.getIsbn()));
            }
            if (q.getReturned() != null) {
                where.add(q.getReturned() ? cb.isNotNull(root.get("returnedDate")) : cb.isNull(root.get("returnedDate")));
            }
            if (startDate != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("startDate"), startDate));
            }
            if (endDate != null) {
                where.add(cb.lessThanOrEqualTo(root.get("startDate"), endDate));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return lendingRepository.findAll(spec,
                PageRequest.of(p.getNumber() - 1, p.getLimit(), Sort.by("startDate", "lendingNumber"))).getContent();
    }

    /**
     * Publishes LendingOverdue once per lending (the P1 monolith declared the event but never published it). Replicas
     * running this together are safe: the flag is saved with the lending's version, so the second replica's
     * transaction fails on commit and its outbox rows roll back with it.
     *
     * @return how many lendings were notified
     */
    @Transactional
    public int notifyOverdueLendings(int batchSize) {
        LocalDate today = today();
        List<Lending> overdue = lendingRepository.findOverdueNotNotified(today, PageRequest.of(0, batchSize));
        for (Lending lending : overdue) {
            lending.markOverdueNotified();
            eventPublisher.lendingOverdue(lending, today);
        }
        lendingRepository.saveAllAndFlush(overdue);
        return overdue.size();
    }

    private String chooseCopy(String isbn, String requestedCopyId) {
        List<BookCopyReplica> copies = copyRepository.findByIsbnOrderByCopyId(isbn);
        Set<String> lent = new HashSet<>(lendingRepository.findLentCopyIds(isbn));
        if (requestedCopyId != null && !requestedCopyId.isBlank()) {
            BookCopyReplica copy = copies.stream().filter(c -> c.getCopyId().equals(requestedCopyId)).findFirst()
                    .orElseThrow(() -> new NotFoundException("Copy " + requestedCopyId + " of book " + isbn
                            + " not found"));
            if (copy.isLost()) {
                throw new ConflictException("Copy " + requestedCopyId + " is lost");
            }
            if (lent.contains(requestedCopyId)) {
                throw new ConflictException("Copy " + requestedCopyId + " is already lent");
            }
            return requestedCopyId;
        }
        return copies.stream()
                .filter(c -> !c.isLost() && !lent.contains(c.getCopyId()))
                .map(BookCopyReplica::getCopyId)
                .findFirst()
                .orElseThrow(() -> new ConflictException("No copy of book " + isbn + " is available for lending"));
    }

    private Lending get(String lendingNumber) {
        return findByLendingNumber(lendingNumber)
                .orElseThrow(() -> new NotFoundException("Lending not found: " + lendingNumber));
    }

    private static LendingRequestContext context(ReaderReplica reader, String genre) {
        return new LendingRequestContext(reader == null ? null : reader.getUsername(),
                reader == null ? null : reader.getFullName(), genre);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static List<Lending> active(List<Lending> lendings) {
        return lendings.stream().filter(Lending::isActive).toList();
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Expected format is YYYY-MM-DD");
        }
    }
}
