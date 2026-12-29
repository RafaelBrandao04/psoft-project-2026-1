package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent RabbitMQ consumers for user identity sync (UserUpdated),
 * RF1 genre consolidation (GenreConsolidationRequested/Cancelled),
 * RF2 reader closure Saga replies (ReaderLoansVerified, ReaderHasActiveLoans, UserAccountDisabled/DisableFailed),
 * and RF3 reader blocking (BookCopyLossReported/Cancelled).
 * Transactions are owned by IdempotentEventProcessor, so a rejected Saga step still publishes its failure event.
 * The names in use are listed in domain-events-catalog.md, section 2.1 (the same in the four services).
 */
@Component
@RequiredArgsConstructor
public class ReaderDomainEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReaderDomainEventsConsumer.class);

    private final ReaderService readerService;
    private final ReaderClosureSagaService closureSagaService;
    private final ReaderLendingService readerLendingService;
    private final IdempotentEventProcessor eventProcessor;
    private final DomainEventParser eventParser;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    @RabbitListener(queues = "${lms.rabbitmq.queues.users:lms.readers.users.queue}")
    public void onUserEventMessage(String rawJson) {
        handleUserEvent(eventParser.parse(rawJson));
    }

    public boolean handleUserEvent(DomainEventEnvelope<JsonNode> envelope) {
        return eventProcessor.process(envelope, "lms-readers.users", () -> {
            if ("UserUpdated".equals(envelope.getEventType())) {
                JsonNode payload = envelope.getPayload();
                readerService.syncUserIdentity(text(payload, "username"), text(payload, "previousUsername"),
                        text(payload, "fullName"), envelope.getOccurredAt());
            }
        });
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.genres:lms.readers.genres.queue}")
    public void onGenreEventMessage(String rawJson) {
        handleGenreEvent(eventParser.parse(rawJson));
    }

    public boolean handleGenreEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        UUID sagaId = eventParser.sagaIdOf(envelope);
        String sourceGenre = text(payload, "sourceGenre");
        String targetGenre = text(payload, "targetGenre");

        return eventProcessor.process(envelope, "lms-readers.genres", () -> {
            if ("GenreConsolidationRequested".equals(envelope.getEventType())) {
                if (sourceGenre.isBlank() || targetGenre.isBlank()) {
                    throw new IllegalArgumentException("sourceGenre and targetGenre must not be blank");
                }
                int updatedCount = readerService.consolidateGenreInterests(sagaId, sourceGenre, targetGenre);
                enqueueGenreResult(sagaId, sourceGenre, targetGenre, updatedCount, null);
            } else if ("GenreConsolidationCancelled".equals(envelope.getEventType())) {
                int reverted = readerService.revertGenreConsolidation(sagaId);
                log.info("[READERS-RF1] Compensated genre consolidation saga {}, reverted {} reader(s).",
                        sagaId, reverted);
            }
        }, rejection -> {
            requireSagaRequest(envelope, "GenreConsolidationRequested", rejection);
            log.warn("[READERS-RF1] Rejected genre consolidation '{}' -> '{}' for saga {}: {}",
                    sourceGenre, targetGenre, sagaId, rejection.getMessage());
            enqueueGenreResult(sagaId, sourceGenre, targetGenre, 0, rejection.getMessage());
        });
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.readers.sagas.queue}")
    public void onSagaEventMessage(String rawJson) {
        handleSagaEvent(eventParser.parse(rawJson));
    }

    public boolean handleSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        String eventType = envelope.getEventType();
        if ("ReaderLoansVerified".equals(eventType)
                || "ReaderHasActiveLoans".equals(eventType)
                || "UserAccountDisabled".equals(eventType)
                || "UserAccountDisableFailed".equals(eventType)) {
            return handleClosureSagaEvent(envelope);
        }
        return handleLossSagaEvent(envelope);
    }

    private boolean handleClosureSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        UUID sagaId = eventParser.sagaIdOf(envelope);
        return eventProcessor.process(envelope, "lms-readers.sagas", () -> {
            switch (envelope.getEventType()) {
                case "ReaderLoansVerified" -> closureSagaService.onLoansVerified(sagaId);
                case "ReaderHasActiveLoans" -> closureSagaService.onReaderHasActiveLoans(sagaId, text(payload, "reason"));
                case "UserAccountDisabled" -> closureSagaService.onUserAccountDisabled(sagaId);
                case "UserAccountDisableFailed" ->
                        closureSagaService.onUserAccountDisableFailed(sagaId, text(payload, "errorReason"));
                default -> log.info("[READERS-RF2] Event type '{}' ignored", envelope.getEventType());
            }
        });
    }

    public boolean handleLossSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        UUID sagaId = eventParser.sagaIdOf(envelope);
        String readerNumber = text(payload, "readerNumber");

        return eventProcessor.process(envelope, "lms-readers.sagas", () -> {
            if ("BookCopyLossReported".equals(envelope.getEventType())) {
                readerService.blockReaderForLoss(sagaId, readerNumber,
                        "Lost copy on lending " + text(payload, "lendingNumber"));
                readerLendingService.registerLoss(sagaId, text(payload, "lendingNumber"), readerNumber,
                        LocalDate.ofInstant(envelope.getOccurredAt() != null ? envelope.getOccurredAt()
                                : Instant.now(), ZoneOffset.UTC));
                enqueueBlockResult(sagaId, readerNumber, true, null);
            } else if ("BookCopyLossCancelled".equals(envelope.getEventType())) {
                boolean reverted = readerService.unblockReaderForLossCompensation(sagaId, readerNumber);
                readerLendingService.revertLoss(sagaId);
                log.info("[READERS-RF3] Compensation for saga {} on reader '{}' reverted={}",
                        sagaId, readerNumber, reverted);
            }
        }, rejection -> {
            requireSagaRequest(envelope, "BookCopyLossReported", rejection);
            log.warn("[READERS-RF3] Rejected block of reader '{}' for saga {}: {}",
                    readerNumber, sagaId, rejection.getMessage());
            enqueueBlockResult(sagaId, readerNumber, false, rejection.getMessage());
        });
    }

    /** Only the request step answers with a failure event. A failed compensation goes to the DLQ (Saga Rule #10). */
    private void requireSagaRequest(DomainEventEnvelope<JsonNode> envelope, String requestType,
            RuntimeException rejection) {
        if (!requestType.equals(envelope.getEventType())) {
            throw rejection;
        }
    }

    private void enqueueGenreResult(UUID sagaId, String sourceGenre, String targetGenre, int updatedCount,
            String errorReason) {
        boolean failed = errorReason != null;
        RabbitmqProperties.RoutingKeys keys = rabbitmqProperties.getRoutingKeys();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", sagaId.toString());
        payload.put("sourceGenre", sourceGenre);
        payload.put("targetGenre", targetGenre);
        payload.put("updatedReadersCount", updatedCount);
        payload.put("errorReason", errorReason);
        outboxWriter.enqueue("GenreConsolidationSaga", sagaId.toString(),
                failed ? "GenreConsolidationReadersFailed" : "GenreConsolidationReadersUpdated",
                failed ? keys.getGenreConsolidationReadersFailed() : keys.getGenreConsolidationReadersUpdated(),
                sagaId, payload);
    }

    private void enqueueBlockResult(UUID sagaId, String readerNumber, boolean blocked, String errorReason) {
        RabbitmqProperties.RoutingKeys keys = rabbitmqProperties.getRoutingKeys();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", sagaId.toString());
        payload.put("readerNumber", readerNumber);
        payload.put("blocked", blocked);
        payload.put("errorReason", errorReason);
        outboxWriter.enqueue("Reader", readerNumber.isBlank() ? sagaId.toString() : readerNumber,
                blocked ? "ReaderBlocked" : "ReaderBlockFailed",
                blocked ? keys.getReaderBlocked() : keys.getReaderBlockFailed(),
                sagaId, payload);
    }

    private static String text(JsonNode node, String field) {
        return DomainEventParser.text(node, field);
    }
}
