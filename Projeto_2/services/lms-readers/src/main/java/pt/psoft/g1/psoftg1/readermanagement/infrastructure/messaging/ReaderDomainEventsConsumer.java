package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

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
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotencyService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent RabbitMQ consumers for user identity sync (UserUpdated),
 * RF1 genre consolidation (GenreConsolidationRequested/Cancelled),
 * and RF3 reader blocking (BookCopyLossReported/Cancelled).
 * Outgoing confirmation/failure events are written atomically via OutboxWriter (Saga Rule #7).
 * [TODO(#34)] Confirm final event names/routing keys once ISSUE-05 is finalized.
 */
@Component
@RequiredArgsConstructor
public class ReaderDomainEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReaderDomainEventsConsumer.class);

    private final ReaderService readerService;
    private final IdempotencyService idempotencyService;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "${lms.rabbitmq.queues.users:lms.readers.users.queue}")
    @Transactional
    public void onUserEventMessage(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        handleUserEvent(parseEnvelope(rawJson));
    }

    @Transactional
    public boolean handleUserEvent(DomainEventEnvelope<JsonNode> envelope) {
        if (isInvalid(envelope)) {
            return false;
        }
        if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), "lms-readers.users")) {
            return false;
        }
        if ("UserUpdated".equals(envelope.getEventType())) {
            String username = text(envelope.getPayload(), "username");
            String fullName = text(envelope.getPayload(), "fullName");
            if (!username.isBlank()) {
                readerService.syncUserIdentity(username, fullName);
            }
        }
        return true;
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.genres:lms.readers.genres.queue}")
    @Transactional
    public void onGenreEventMessage(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        handleGenreEvent(parseEnvelope(rawJson));
    }

    @Transactional
    public boolean handleGenreEvent(DomainEventEnvelope<JsonNode> envelope) {
        if (isInvalid(envelope)) {
            return false;
        }
        if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), "lms-readers.genres")) {
            return false;
        }

        JsonNode payload = envelope.getPayload();
        UUID sagaId = resolveSagaId(envelope, payload);

        if ("GenreConsolidationRequested".equals(envelope.getEventType())) {
            String sourceGenre = text(payload, "sourceGenre");
            String targetGenre = text(payload, "targetGenre");
            try {
                if (sourceGenre.isBlank() || targetGenre.isBlank()) {
                    throw new IllegalArgumentException("sourceGenre and targetGenre must not be blank");
                }
                int updatedCount = readerService.consolidateGenreInterests(sagaId, sourceGenre, targetGenre);
                Map<String, Object> outPayload = new LinkedHashMap<>();
                outPayload.put("sagaId", sagaId.toString());
                outPayload.put("sourceGenre", sourceGenre);
                outPayload.put("targetGenre", targetGenre);
                outPayload.put("updatedReadersCount", updatedCount);
                outPayload.put("errorReason", null);

                outboxWriter.enqueue(
                        "GenreConsolidationSaga",
                        sagaId.toString(),
                        "GenreConsolidationReadersUpdated",
                        rabbitmqProperties.getRoutingKeys().getGenreConsolidationReadersUpdated(),
                        sagaId,
                        outPayload);
            } catch (RuntimeException ex) {
                log.warn("[READERS-RF1] Failed to consolidate genre '{}' -> '{}' for saga {}: {}",
                        sourceGenre, targetGenre, sagaId, ex.getMessage());
                Map<String, Object> failPayload = new LinkedHashMap<>();
                failPayload.put("sagaId", sagaId.toString());
                failPayload.put("sourceGenre", sourceGenre);
                failPayload.put("targetGenre", targetGenre);
                failPayload.put("updatedReadersCount", 0);
                failPayload.put("errorReason", ex.getMessage());

                outboxWriter.enqueue(
                        "GenreConsolidationSaga",
                        sagaId.toString(),
                        "GenreConsolidationReadersFailed",
                        rabbitmqProperties.getRoutingKeys().getGenreConsolidationReadersFailed(),
                        sagaId,
                        failPayload);
            }
        } else if ("GenreConsolidationCancelled".equals(envelope.getEventType())) {
            int reverted = readerService.revertGenreConsolidation(sagaId);
            log.info("[READERS-RF1] Compensated genre consolidation saga {}, reverted {} reader(s).", sagaId, reverted);
        }
        return true;
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.readers.sagas.queue}")
    @Transactional
    public void onSagaEventMessage(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        handleLossSagaEvent(parseEnvelope(rawJson));
    }

    @Transactional
    public boolean handleLossSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        if (isInvalid(envelope)) {
            return false;
        }
        if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), "lms-readers.sagas")) {
            return false;
        }

        JsonNode payload = envelope.getPayload();
        UUID sagaId = resolveSagaId(envelope, payload);
        String readerNumber = text(payload, "readerNumber");

        if ("BookCopyLossReported".equals(envelope.getEventType())) {
            String lendingNumber = text(payload, "lendingNumber");
            try {
                readerService.blockReaderForLoss(sagaId, readerNumber, "Lost copy on lending " + lendingNumber);
                Map<String, Object> outPayload = new LinkedHashMap<>();
                outPayload.put("sagaId", sagaId.toString());
                outPayload.put("readerNumber", readerNumber);
                outPayload.put("blocked", true);
                outPayload.put("errorReason", null);

                outboxWriter.enqueue(
                        "Reader",
                        readerNumber,
                        "ReaderBlocked",
                        rabbitmqProperties.getRoutingKeys().getReaderBlocked(),
                        sagaId,
                        outPayload);
            } catch (RuntimeException ex) {
                log.warn("[READERS-RF3] Failed to block reader '{}' for saga {}: {}",
                        readerNumber, sagaId, ex.getMessage());
                Map<String, Object> failPayload = new LinkedHashMap<>();
                failPayload.put("sagaId", sagaId.toString());
                failPayload.put("readerNumber", readerNumber);
                failPayload.put("blocked", false);
                failPayload.put("errorReason", ex.getMessage());

                outboxWriter.enqueue(
                        "Reader",
                        readerNumber,
                        "ReaderBlockFailed",
                        rabbitmqProperties.getRoutingKeys().getReaderBlockFailed(),
                        sagaId,
                        failPayload);
            }
        } else if ("BookCopyLossCancelled".equals(envelope.getEventType())) {
            boolean reverted = readerService.unblockReaderForLossCompensation(sagaId, readerNumber);
            log.info("[READERS-RF3] Compensation for saga {} on reader '{}' reverted={}",
                    sagaId, readerNumber, reverted);
        }
        return true;
    }

    private boolean isInvalid(DomainEventEnvelope<JsonNode> envelope) {
        return envelope == null || envelope.getEventId() == null
                || envelope.getEventType() == null || envelope.getPayload() == null;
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
            throw new IllegalArgumentException("Failed to deserialize domain event envelope", ex);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : "";
    }
}
