package pt.psoft.g1.psoftg1.lendingmanagement.eligibility;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingRequestContext;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingPolicyService;
import pt.psoft.g1.psoftg1.replicas.model.BookReplica;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * Answers "may this reader borrow, and for how long?" without creating a lending: read-only and without locks. The
 * steps follow LendingService.create on purpose, instead of changing it: while the feature is dark, the code that
 * creates lendings stays as it was, and the shadow execution shows whether both agree.
 */
@Service
@RequiredArgsConstructor
public class LendingEligibilityService {

    private final ReaderReplicaRepository readerRepository;
    private final LendingRepository lendingRepository;
    private final BookReplicaRepository bookRepository;
    private final LendingPolicyService policyService;
    private final Clock clock;

    /** Without an isbn (null), the policies that depend on the genre of the book are left out. */
    @Transactional(readOnly = true, timeout = 5)
    public LendingEligibility check(String readerNumber, String isbn) {
        return check(readerNumber, null, () -> isbn == null ? null : bookRepository.findById(isbn)
                .map(BookReplica::getGenre).orElseThrow(() -> new NotFoundException("Book not found: " + isbn)));
    }

    /** What the answer was just before the lending was created: as if it did not exist. */
    @Transactional(readOnly = true, timeout = 5)
    public LendingEligibility checkBefore(Lending created) {
        return check(created.getReaderNumber(), created.getLendingNumber(), created::getGenre);
    }

    private LendingEligibility check(String readerNumber, String ignoredLendingNumber, Supplier<String> bookGenre) {
        LocalDate today = LocalDate.now(clock);
        ReaderReplica reader = readerRepository.findById(readerNumber)
                .orElseThrow(() -> new NotFoundException("Reader not found: " + readerNumber));
        String refusal = reader.lendingRefusal();
        if (refusal != null) {
            return LendingEligibility.refused(readerNumber, refusal);
        }
        String genre = bookGenre.get(); // after the reader, as in create
        List<Lending> lendings = lendingRepository.findByReaderNumber(readerNumber).stream()
                .filter(l -> !l.getLendingNumber().equals(ignoredLendingNumber)).toList();
        List<Lending> active = lendings.stream().filter(Lending::isActive).toList();
        if (active.stream().anyMatch(Lending::isLossPending)) {
            return LendingEligibility.refused(readerNumber,
                    "Reader " + readerNumber + " has a reported loss still being processed");
        }
        LendingPolicy policy = policyService.current().resolve(
                new LendingRequestContext(reader.getUsername(), reader.getFullName(), genre), lendings, today);
        try {
            policy.validateCanLend(active, today);
        } catch (LendingForbiddenException ex) {
            return LendingEligibility.refused(readerNumber, ex.getMessage());
        }
        return LendingEligibility.accepted(readerNumber, policy.getName(),
                today.plusDays(policy.lendingPeriodInDays(active)), active.size());
    }
}
