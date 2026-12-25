package pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotencyService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent RabbitMQ consumer for RF2 account deactivation and compensation (ISSUE-08 / ISSUE-09).
 * [TODO(#34)] Confirm final event names and routing keys once ISSUE-05 is finalized.
 */
@Component
@RequiredArgsConstructor
public class UserSagaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserSagaEventConsumer.class);
    private static final String CONSUMER_NAME = "lms-authnusers.sagas";

    private final UserService userService;
    private final IdempotencyService idempotencyService;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.authnusers.sagas.queue}")
    @Transactional
    public void onSagaEventMessage(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        handleSagaEvent(parseEnvelope(rawJson));
    }

    @Transactional
    public boolean handleSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        if (envelope == null || envelope.getEventId() == null
                || envelope.getEventType() == null || envelope.getPayload() == null) {
            return false;
        }
        if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), CONSUMER_NAME)) {
            return false;
        }

        JsonNode payload = envelope.getPayload();
        UUID sagaId = resolveSagaId(envelope, payload);
        String readerNumber = text(payload, "readerNumber");
        String username = text(payload, "username");

        if ("ReaderLoansVerified".equals(envelope.getEventType())) {
            try {
                if (username.isBlank()) {
                    throw new IllegalArgumentException("username must not be blank");
                }
                userService.disableAccountByUsername(username, sagaId);

                Map<String, Object> outPayload = new LinkedHashMap<>();
                outPayload.put("sagaId", sagaId.toString());
                outPayload.put("readerNumber", readerNumber);
                outPayload.put("username", username);
                outPayload.put("disabled", true);
                outPayload.put("errorReason", null);

                outboxWriter.enqueue(
                        "User",
                        username,
                        "UserAccountDisabled",
                        rabbitmqProperties.getRoutingKeys().getUserAccountDisabled(),
                        sagaId,
                        outPayload);
            } catch (RuntimeException ex) {
                log.warn("[USERS-RF2] Failed to disable user '{}' for saga {}: {}", username, sagaId, ex.getMessage());
                Map<String, Object> failPayload = new LinkedHashMap<>();
                failPayload.put("sagaId", sagaId.toString());
                failPayload.put("readerNumber", readerNumber);
                failPayload.put("username", username);
                failPayload.put("disabled", false);
                failPayload.put("errorReason", ex.getMessage());

                outboxWriter.enqueue(
                        "User",
                        username.isBlank() ? sagaId.toString() : username,
                        "UserAccountDisableFailed",
                        rabbitmqProperties.getRoutingKeys().getUserAccountDisableFailed(),
                        sagaId,
                        failPayload);
            }
        } else if ("ReaderClosureCancelled".equals(envelope.getEventType())) {
            boolean reactivated = userService.reactivateAccountIfDisabledBySaga(username, sagaId);
            log.info("[USERS-RF2] Compensation for saga {} on user '{}' reactivated={}", sagaId, username, reactivated);
        }
        return true;
    }

    private UUID resolveSagaId(DomainEventEnvelope<JsonNode> envelope, JsonNode payload) {
        String sagaStr = text(payload, "sagaId");
        if (!sagaStr.isBlank()) {
            return UUID.fromString(sagaStr);
        }
        return envelope.getCorrelationId() != null ? envelope.getCorrelationId() : envelope.getEventId();
    }

    private DomainEventEnvelope<JsonNode> parseEnvelope(String rawJson) {
        try {
            return objectMapper.readValue(rawJson, new TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to deserialize saga event envelope", ex);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : "";
    }
}
