package pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent RabbitMQ consumer for RF2 account deactivation and compensation (ISSUE-08 / ISSUE-09).
 * Transactions are owned by IdempotentEventProcessor, so a rejected Saga step still publishes its failure event.
 * The names in use are listed in domain-events-catalog.md, section 2.1 (the same in the four services).
 */
@Component
@RequiredArgsConstructor
public class UserSagaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserSagaEventConsumer.class);
    private static final String CONSUMER_NAME = "lms-authnusers.sagas";

    private final UserService userService;
    private final IdempotentEventProcessor eventProcessor;
    private final DomainEventParser eventParser;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.authnusers.sagas.queue}")
    public void onSagaEventMessage(String rawJson) {
        handleSagaEvent(eventParser.parse(rawJson));
    }

    public boolean handleSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        UUID sagaId = eventParser.sagaIdOf(envelope);
        String readerNumber = DomainEventParser.text(payload, "readerNumber");
        String username = DomainEventParser.text(payload, "username");

        return eventProcessor.process(envelope, CONSUMER_NAME, () -> {
            if ("ReaderLoansVerified".equals(envelope.getEventType())) {
                if (username.isBlank()) {
                    throw new IllegalArgumentException("username must not be blank");
                }
                userService.disableAccountByUsername(username, sagaId);
                enqueueDisableResult(sagaId, readerNumber, username, true, null);
            } else if ("ReaderClosureCancelled".equals(envelope.getEventType())) {
                boolean reactivated = userService.reactivateAccountIfDisabledBySaga(username, sagaId);
                log.info("[USERS-RF2] Compensation for saga {} on user '{}' reactivated={}",
                        sagaId, username, reactivated);
            }
        }, rejection -> {
            if (!"ReaderLoansVerified".equals(envelope.getEventType())) {
                // A failed compensation has no failure event: it goes to the DLQ (Saga Rule #10).
                throw rejection;
            }
            log.warn("[USERS-RF2] Rejected deactivation of user '{}' for saga {}: {}",
                    username, sagaId, rejection.getMessage());
            enqueueDisableResult(sagaId, readerNumber, username, false, rejection.getMessage());
        });
    }

    private void enqueueDisableResult(UUID sagaId, String readerNumber, String username, boolean disabled,
            String errorReason) {
        RabbitmqProperties.RoutingKeys keys = rabbitmqProperties.getRoutingKeys();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", sagaId.toString());
        payload.put("readerNumber", readerNumber);
        payload.put("username", username);
        payload.put("disabled", disabled);
        payload.put("errorReason", errorReason);
        outboxWriter.enqueue("User", username.isBlank() ? sagaId.toString() : username,
                disabled ? "UserAccountDisabled" : "UserAccountDisableFailed",
                disabled ? keys.getUserAccountDisabled() : keys.getUserAccountDisableFailed(),
                sagaId, payload);
    }
}
