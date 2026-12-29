package pt.psoft.g1.psoftg1.readermanagement.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSagaStatus;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * RF2 — close a reader's membership and disable their login account in one request, as a choreographed Saga
 * with lms-lendings and lms-authnusers (fan-out / fan-in, ISSUE-09).
 * <ol>
 * <li>{@link #start}: locks the reader row, marks it PENDING_CLOSURE, saves ReaderClosureSaga(PENDING) and enqueues
 * ReaderClosureRequested through the Outbox in one local transaction.</li>
 * <li>lms-lendings checks active loans. If there are active loans it publishes ReaderHasActiveLoans
 * ({@link #onReaderHasActiveLoans}), reverting the reader to ACTIVE with no cancellation event. If there are none it
 * keeps the reader temporarily blocked (PENDING_CLOSURE) and publishes ReaderLoansVerified (fan-out to both
 * lms-readers and lms-authnusers in parallel).</li>
 * <li>{@link #onLoansVerified} and {@link #onUserAccountDisabled} may arrive in either order. Once both flags are
 * set, lms-readers transitions the reader to CLOSED, completes the Saga and publishes ReaderMembershipClosed.</li>
 * <li>{@link #onUserAccountDisableFailed}: reverts the reader to ACTIVE, fails the Saga and publishes
 * ReaderClosureCancelled so lms-lendings releases its temporary block.</li>
 * <li>{@link #cancelOverdue}: lms-readers, the service that waits, cancels Sagas past their deadline and publishes
 * ReaderClosureCancelled; late confirmations re-emit ReaderClosureCancelled (idempotent compensation).</li>
 * </ol>
 */
@Service
public class ReaderClosureSagaService {

    private static final Logger log = LoggerFactory.getLogger(ReaderClosureSagaService.class);

    static final String AGGREGATE_TYPE = "ReaderClosureSaga";
    static final String REQUESTED = "ReaderClosureRequested";
    static final String MEMBERSHIP_CLOSED = "ReaderMembershipClosed";
    static final String CANCELLED = "ReaderClosureCancelled";
    static final String READER_UPDATED = "ReaderUpdated";
    static final String TIMEOUT_REASON = "SAGA_TIMEOUT";

    private final ReaderRepository readerRepository;
    private final ReaderClosureSagaRepository sagaRepository;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties.RoutingKeys routingKeys;
    private final Duration timeout;
    private final int overdueBatchSize;

    public ReaderClosureSagaService(
            ReaderRepository readerRepository,
            ReaderClosureSagaRepository sagaRepository,
            OutboxWriter outboxWriter,
            RabbitmqProperties rabbitmqProperties,
            @Value("${lms.sagas.reader-closure.timeout:60s}") Duration timeout,
            @Value("${lms.sagas.reader-closure.batch-size:20}") int overdueBatchSize) {
        this.readerRepository = readerRepository;
        this.sagaRepository = sagaRepository;
        this.outboxWriter = outboxWriter;
        this.routingKeys = rabbitmqProperties.getRoutingKeys();
        this.timeout = timeout;
        this.overdueBatchSize = overdueBatchSize > 0 ? overdueBatchSize : 20;
    }

    /**
     * Starts the RF2 Saga. Locks the reader row so concurrent closure requests for the same reader are serialized.
     */
    @Transactional
    public ReaderClosureSaga start(String readerNumber) {
        if (readerNumber == null || readerNumber.isBlank()) {
            throw new IllegalArgumentException("readerNumber must not be blank");
        }
        String normalizedNumber = readerNumber.trim();
        ReaderDetails reader = readerRepository.findByReaderNumberForUpdate(normalizedNumber)
                .orElseThrow(() -> new NotFoundException("Reader not found: " + normalizedNumber));

        if (sagaRepository.existsByReaderNumberAndStatus(normalizedNumber, ReaderClosureSagaStatus.PENDING)) {
            throw new ConflictException("A closure request for reader '" + normalizedNumber + "' is still pending");
        }

        reader.requestClosure();
        readerRepository.save(reader);

        UUID sagaId = UUID.randomUUID();
        ReaderClosureSaga saga = sagaRepository.save(
                new ReaderClosureSaga(sagaId, reader.getReaderNumber(), reader.getUsername(), Instant.now(), timeout));

        outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), REQUESTED,
                routingKeys.getReaderClosureRequested(), saga.getSagaId(), basePayload(saga));
        log.info("[READERS-RF2] Saga {} started for reader '{}' (username='{}', deadline={})",
                saga.getSagaId(), saga.getReaderNumber(), saga.getUsername(), saga.getDeadline());
        return saga;
    }

    @Transactional(readOnly = true)
    public ReaderClosureSaga findBySagaId(UUID sagaId) {
        return sagaRepository.findById(sagaId)
                .orElseThrow(() -> new NotFoundException(ReaderClosureSaga.class, sagaId.toString()));
    }

    /** lms-lendings confirmed zero active loans and locked the local reader replica as PENDING_CLOSURE. */
    @Transactional
    public void onLoansVerified(UUID sagaId) {
        Optional<ReaderClosureSaga> found = sagaRepository.findBySagaIdForUpdate(sagaId);
        if (found.isEmpty()) {
            log.warn("[READERS-RF2] ReaderLoansVerified for unknown Saga {} ignored", sagaId);
            return;
        }
        ReaderClosureSaga saga = found.get();
        switch (saga.getStatus()) {
            case PENDING -> {
                saga.markLoansVerified();
                tryCompleteOrSave(saga);
            }
            case CANCELLED, FAILED -> {
                enqueueCancelled(saga, "LATE_CONFIRMATION_AFTER_" + saga.getStatus());
                log.warn("[READERS-RF2] Late ReaderLoansVerified for {} Saga {}: compensation sent again",
                        saga.getStatus(), sagaId);
            }
            default -> log.info("[READERS-RF2] ReaderLoansVerified for Saga {} in state {} ignored",
                    sagaId, saga.getStatus());
        }
    }

    /** lms-authnusers disabled the user account logically. */
    @Transactional
    public void onUserAccountDisabled(UUID sagaId) {
        Optional<ReaderClosureSaga> found = sagaRepository.findBySagaIdForUpdate(sagaId);
        if (found.isEmpty()) {
            log.warn("[READERS-RF2] UserAccountDisabled for unknown Saga {} ignored", sagaId);
            return;
        }
        ReaderClosureSaga saga = found.get();
        switch (saga.getStatus()) {
            case PENDING -> {
                saga.markAccountDisabled();
                tryCompleteOrSave(saga);
            }
            case CANCELLED, FAILED -> {
                enqueueCancelled(saga, "LATE_CONFIRMATION_AFTER_" + saga.getStatus());
                log.warn("[READERS-RF2] Late UserAccountDisabled for {} Saga {}: compensation sent again",
                        saga.getStatus(), sagaId);
            }
            default -> log.info("[READERS-RF2] UserAccountDisabled for Saga {} in state {} ignored",
                    sagaId, saga.getStatus());
        }
    }

    /** lms-lendings rejected closure due to active loans: no participant altered state, so no compensation event. */
    @Transactional
    public void onReaderHasActiveLoans(UUID sagaId, String reason) {
        sagaRepository.findBySagaIdForUpdate(sagaId).ifPresentOrElse(saga -> {
            if (saga.isPending()) {
                revertReaderToActive(saga.getReaderNumber());
                saga.reject(reason, Instant.now());
                sagaRepository.save(saga);
                log.info("[READERS-RF2] Saga {} rejected for reader '{}': {}",
                        sagaId, saga.getReaderNumber(), saga.getFailureReason());
            } else {
                log.info("[READERS-RF2] ReaderHasActiveLoans for Saga {} in state {} ignored",
                        sagaId, saga.getStatus());
            }
        }, () -> log.warn("[READERS-RF2] ReaderHasActiveLoans for unknown Saga {} ignored", sagaId));
    }

    /** lms-authnusers failed to disable the account: revert reader and cancel so lms-lendings releases its block. */
    @Transactional
    public void onUserAccountDisableFailed(UUID sagaId, String reason) {
        sagaRepository.findBySagaIdForUpdate(sagaId).ifPresentOrElse(saga -> {
            if (saga.isPending()) {
                revertReaderToActive(saga.getReaderNumber());
                saga.fail(reason, Instant.now());
                sagaRepository.save(saga);
                enqueueCancelled(saga, saga.getFailureReason());
                log.warn("[READERS-RF2] Saga {} failed in lms-authnusers for reader '{}': {}",
                        sagaId, saga.getReaderNumber(), saga.getFailureReason());
            } else {
                log.info("[READERS-RF2] UserAccountDisableFailed for Saga {} in state {} ignored",
                        sagaId, saga.getStatus());
            }
        }, () -> log.warn("[READERS-RF2] UserAccountDisableFailed for unknown Saga {} ignored", sagaId));
    }

    /** Cancels PENDING Sagas whose deadline passed, reverts the reader to ACTIVE, and emits cancellation. */
    @Transactional
    public int cancelOverdue(Instant now) {
        List<ReaderClosureSaga> overdue = sagaRepository.findOverdueLocked(now, overdueBatchSize);
        for (ReaderClosureSaga saga : overdue) {
            revertReaderToActive(saga.getReaderNumber());
            saga.cancel(TIMEOUT_REASON, now);
            sagaRepository.save(saga);
            enqueueCancelled(saga, TIMEOUT_REASON);
            log.warn("[READERS-RF2] Saga {} cancelled: deadline {} passed for reader '{}'",
                    saga.getSagaId(), saga.getDeadline(), saga.getReaderNumber());
        }
        return overdue.size();
    }

    private void tryCompleteOrSave(ReaderClosureSaga saga) {
        if (saga.isReadyToComplete()) {
            ReaderDetails reader = readerRepository.findByReaderNumberForUpdate(saga.getReaderNumber())
                    .orElseThrow(() -> new NotFoundException("Reader not found: " + saga.getReaderNumber()));
            reader.completeClosure();
            readerRepository.save(reader);

            saga.complete(Instant.now());
            sagaRepository.save(saga);

            Map<String, Object> payload = basePayload(saga);
            payload.put("membershipStatus", reader.getMembershipStatus().name());
            outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), MEMBERSHIP_CLOSED,
                    routingKeys.getReaderMembershipClosed(), saga.getSagaId(), payload);
            log.info("[READERS-RF2] Saga {} completed for reader '{}' (username='{}')",
                    saga.getSagaId(), saga.getReaderNumber(), saga.getUsername());
        } else {
            sagaRepository.save(saga);
            log.info("[READERS-RF2] Saga {} partial confirmation recorded (loansVerified={}, accountDisabled={})",
                    saga.getSagaId(), saga.isLoansVerified(), saga.isAccountDisabled());
        }
    }

    /**
     * Publishes ReaderUpdated as well: a reader event sent while the Saga was open (e.g. a name change) carried
     * PENDING_CLOSURE, and without a newer one lms-lendings would keep refusing new lendings.
     */
    private void revertReaderToActive(String readerNumber) {
        readerRepository.findByReaderNumberForUpdate(readerNumber).ifPresent(reader -> {
            reader.cancelClosure();
            ReaderDetails saved = readerRepository.saveAndFlush(reader);
            outboxWriter.enqueue("Reader", saved.getReaderNumber(), READER_UPDATED, routingKeys.getReaderUpdated(),
                    null, ReaderServiceImpl.buildReaderProjectionPayload(saved));
        });
    }

    private void enqueueCancelled(ReaderClosureSaga saga, String reason) {
        Map<String, Object> payload = basePayload(saga);
        payload.put("reason", reason);
        outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), CANCELLED,
                routingKeys.getReaderClosureCancelled(), saga.getSagaId(), payload);
    }

    private static Map<String, Object> basePayload(ReaderClosureSaga saga) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", saga.getSagaId().toString());
        payload.put("readerNumber", saga.getReaderNumber());
        payload.put("username", saga.getUsername());
        return payload;
    }
}
