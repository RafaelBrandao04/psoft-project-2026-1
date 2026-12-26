package pt.psoft.g1.psoftg1.shared.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;

import java.util.function.Consumer;

/**
 * Runs the local transaction of an event consumer (Saga Rules #7 and #8).
 * <ul>
 * <li>Success: idempotency claim, domain change and confirmation event commit together.</li>
 * <li>Business rejection: that transaction rolls back completely and a <b>second</b> transaction stores the claim
 * and the failure event. Both cannot share one transaction, because the exception thrown by the domain service
 * already marked it as rollback-only.</li>
 * <li>Technical error (database, optimistic lock, ...): propagates, so the listener retries and then uses the DLQ.</li>
 * </ul>
 * Callers must not open a transaction of their own around this component.
 */
@Component
public class IdempotentEventProcessor {

    private final TransactionTemplate transactionTemplate;
    private final IdempotencyService idempotencyService;

    public IdempotentEventProcessor(PlatformTransactionManager transactionManager,
            IdempotencyService idempotencyService) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.idempotencyService = idempotencyService;
    }

    /** Processes an event that has no failure event: every exception propagates to the listener. */
    public boolean process(DomainEventEnvelope<?> envelope, String consumerName, Runnable action) {
        return claimAndRun(envelope, consumerName, action);
    }

    /** Processes a Saga step that must always answer with a confirmation or a failure event. */
    public boolean process(DomainEventEnvelope<?> envelope, String consumerName, Runnable action,
            Consumer<RuntimeException> onBusinessRejection) {
        try {
            return claimAndRun(envelope, consumerName, action);
        } catch (NotFoundException | ConflictException | IllegalArgumentException rejection) {
            return claimAndRun(envelope, consumerName, () -> onBusinessRejection.accept(rejection));
        }
    }

    private boolean claimAndRun(DomainEventEnvelope<?> envelope, String consumerName, Runnable action) {
        Boolean processed = transactionTemplate.execute(status -> {
            if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), consumerName)) {
                // A concurrent duplicate leaves the transaction unusable: roll back quietly and acknowledge.
                status.setRollbackOnly();
                return false;
            }
            action.run();
            return true;
        });
        return Boolean.TRUE.equals(processed);
    }
}
