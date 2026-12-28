package pt.psoft.g1.psoftg1.lendingmanagement.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.BookCopyLoss;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumber;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.BookCopyLossRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * RF3: a librarian reports the copy of an active lending as lost, as a choreographed Saga.
 * <ol>
 * <li>{@link #report}: marks the lending as having a pending loss, records the Saga as PENDING and publishes
 * BookCopyLossReported, in one local transaction.</li>
 * <li>lms-books (copy lost) and lms-readers (reader blocked) react in parallel, each with a confirmation or a
 * failure.</li>
 * <li>Both confirmed: the lending is closed as LOST. One failed, or no reply before the deadline: the lending goes
 * on as before and BookCopyLossCancelled asks the participants to undo their step; each one undoes it only if this
 * Saga made it.</li>
 * </ol>
 * Locks are always taken in the order Saga, reader, lending.
 */
@Service
public class BookCopyLossService {

    static final String TIMEOUT = "SAGA_TIMEOUT";
    static final String PARTICIPANT_FAILURE = "PARTICIPANT_FAILURE";
    static final String LATE_CONFIRMATION = "LATE_CONFIRMATION";

    private static final Logger log = LoggerFactory.getLogger(BookCopyLossService.class);

    private final BookCopyLossRepository lossRepository;
    private final LendingRepository lendingRepository;
    private final ReaderReplicaRepository readerRepository;
    private final LendingEventPublisher eventPublisher;
    private final Clock clock;
    private final Duration timeout;
    private final int batchSize;

    public BookCopyLossService(BookCopyLossRepository lossRepository, LendingRepository lendingRepository,
            ReaderReplicaRepository readerRepository, LendingEventPublisher eventPublisher, Clock clock,
            @Value("${lms.sagas.book-copy-loss.timeout:60s}") Duration timeout,
            @Value("${lms.sagas.book-copy-loss.batch-size:20}") int batchSize) {
        this.lossRepository = lossRepository;
        this.lendingRepository = lendingRepository;
        this.readerRepository = readerRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.timeout = timeout;
        this.batchSize = batchSize;
    }

    /** The lending row is locked, so of two simultaneous reports only the first starts a Saga. */
    @Transactional
    public BookCopyLoss report(String lendingNumber) {
        String number = LendingNumber.parse(lendingNumber).toString();
        Lending lending = lendingRepository.findForUpdate(number)
                .orElseThrow(() -> new NotFoundException("Lending not found: " + number));
        UUID sagaId = UUID.randomUUID();
        lending.reportLoss(sagaId);
        lendingRepository.save(lending);
        BookCopyLoss loss = lossRepository.save(
                BookCopyLoss.report(sagaId, lending, LocalDate.now(clock), clock.instant(), timeout));
        eventPublisher.bookCopyLossReported(loss);
        log.info("[LENDINGS-RF3] Saga {} started: copy {} of lending {} reported lost (deadline {})", sagaId,
                loss.getCopyId(), number, loss.getDeadline());
        return loss;
    }

    @Transactional(readOnly = true)
    public BookCopyLoss findBySagaId(UUID sagaId) {
        return lossRepository.findById(sagaId)
                .orElseThrow(() -> new NotFoundException("Loss not found: " + sagaId));
    }

    /** lms-books marked the copy as lost. Runs in the consumer's transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void copyMarkedLost(UUID sagaId) {
        find(sagaId).ifPresent(loss -> confirm(loss, "lms-books", loss::confirmCopyMarkedLost));
    }

    /** lms-readers blocked the reader. Runs in the consumer's transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void readerBlocked(UUID sagaId, Instant blockedAt) {
        find(sagaId).ifPresent(loss -> confirm(loss, "lms-readers",
                () -> loss.confirmReaderBlocked(blockedAt != null ? blockedAt : clock.instant())));
    }

    /** A participant refused its step. The other one works in parallel, so it may have to undo its own. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void participantFailed(UUID sagaId, String participant, String reason) {
        find(sagaId).ifPresent(loss -> {
            if (!loss.isPending()) {
                log.info("[LENDINGS-RF3] Failure of {} for Saga {} in state {} ignored", participant, sagaId,
                        loss.getStatus());
                return;
            }
            loss.fail(participant + ": " + (reason == null || reason.isBlank() ? "refused" : reason),
                    clock.instant());
            undo(loss, PARTICIPANT_FAILURE);
            log.warn("[LENDINGS-RF3] Saga {} failed: {}", sagaId, loss.getFailureReason());
        });
    }

    /**
     * Cancels the Sagas still waiting for a reply after their deadline.
     *
     * @return how many were cancelled
     */
    @Transactional
    public int cancelOverdue(Instant now) {
        List<BookCopyLoss> overdue = lossRepository.findOverdueLocked(now, batchSize);
        for (BookCopyLoss loss : overdue) {
            loss.cancel(TIMEOUT, now);
            undo(loss, TIMEOUT);
            log.warn("[LENDINGS-RF3] Saga {} cancelled at the deadline (copy lost={}, reader blocked={})",
                    loss.getSagaId(), loss.isCopyMarkedLost(), loss.isReaderBlocked());
        }
        return overdue.size();
    }

    private Optional<BookCopyLoss> find(UUID sagaId) {
        Optional<BookCopyLoss> loss = lossRepository.findForUpdate(sagaId);
        if (loss.isEmpty()) {
            log.warn("[LENDINGS-RF3] Reply for unknown Saga {} ignored", sagaId);
        }
        return loss;
    }

    private void confirm(BookCopyLoss loss, String participant, Runnable confirmation) {
        if (loss.isUndone()) {
            // The participant may have applied its step after the cancellation: ask again (undoing is idempotent).
            eventPublisher.bookCopyLossCancelled(loss, LATE_CONFIRMATION);
            log.warn("[LENDINGS-RF3] Late confirmation of {} for Saga {}: compensation sent again", participant,
                    loss.getSagaId());
            return;
        }
        if (!loss.isPending()) {
            log.info("[LENDINGS-RF3] Confirmation of {} for completed Saga {} ignored", participant,
                    loss.getSagaId());
            return;
        }
        confirmation.run();
        if (loss.isConfirmedByAll()) {
            complete(loss);
        }
        lossRepository.save(loss);
    }

    private void complete(BookCopyLoss loss) {
        // lms-readers answers with ReaderBlocked but publishes no ReaderUpdated, so the replica is blocked here.
        readerRepository.findForUpdate(loss.getReaderNumber()).ifPresent(reader -> {
            if (reader.blockForLoss(loss.getReaderBlockedAt())) {
                readerRepository.save(reader);
            }
        });
        Lending lending = lendingOf(loss);
        lending.closeAsLost(loss.getSagaId(), loss.getReportedDate());
        lendingRepository.save(lending);
        loss.complete(clock.instant());
        log.info("[LENDINGS-RF3] Saga {} completed: lending {} closed as LOST", loss.getSagaId(),
                loss.getLendingNumber());
    }

    private void undo(BookCopyLoss loss, String reason) {
        Lending lending = lendingOf(loss);
        if (lending.releaseLoss(loss.getSagaId())) {
            lendingRepository.save(lending);
        }
        lossRepository.save(loss);
        eventPublisher.bookCopyLossCancelled(loss, reason);
    }

    private Lending lendingOf(BookCopyLoss loss) {
        return lendingRepository.findForUpdate(loss.getLendingNumber())
                .orElseThrow(() -> new IllegalStateException("Lending " + loss.getLendingNumber() + " of loss "
                        + loss.getSagaId() + " does not exist"));
    }
}
