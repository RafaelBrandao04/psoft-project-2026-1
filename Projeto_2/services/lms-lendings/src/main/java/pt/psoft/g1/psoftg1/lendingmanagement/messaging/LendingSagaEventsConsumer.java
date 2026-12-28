package pt.psoft.g1.psoftg1.lendingmanagement.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.lendingmanagement.services.BookCopyLossService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService.LoansVerification;
import pt.psoft.g1.psoftg1.replicas.services.ReplicaService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Saga steps of lms-lendings. RF2 (close membership): ReaderClosureRequested is always answered, with
 * ReaderLoansVerified or ReaderHasActiveLoans; ReaderMembershipClosed ends the Saga and ReaderClosureCancelled
 * compensates. RF3 (lost copy): the replies of lms-books and lms-readers to BookCopyLossReported.
 */
@Component
@RequiredArgsConstructor
public class LendingSagaEventsConsumer {

    static final String CONSUMER = "lms-lendings.sagas";
    static final String CLOSURE_REQUESTED = "ReaderClosureRequested";

    private static final Logger log = LoggerFactory.getLogger(LendingSagaEventsConsumer.class);

    private final IdempotentEventProcessor eventProcessor;
    private final DomainEventParser eventParser;
    private final ReaderClosureService closureService;
    private final BookCopyLossService lossService;
    private final ReplicaService replicaService;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.lendings.sagas.queue}")
    public void onSagaMessage(String rawJson) {
        handleSagaEvent(eventParser.parse(rawJson));
    }

    public boolean handleSagaEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode p = envelope.getPayload();
        UUID sagaId = eventParser.sagaIdOf(envelope);
        String readerNumber = text(p, "readerNumber");
        String username = text(p, "username");

        return eventProcessor.process(envelope, CONSUMER, () -> {
            switch (envelope.getEventType()) {
                case CLOSURE_REQUESTED -> answerClosure(sagaId, readerNumber, username,
                        closureService.verifyNoActiveLoans(sagaId, readerNumber));
                case "ReaderMembershipClosed" -> {
                    closureService.membershipClosed(sagaId, readerNumber);
                    log.info("[LENDINGS-RF2] Saga {} closed the membership of reader {}", sagaId, readerNumber);
                }
                case "ReaderClosureCancelled" -> {
                    boolean released = closureService.closureCancelled(sagaId, readerNumber);
                    log.info("[LENDINGS-RF2] Compensation of saga {} on reader {} released={}", sagaId,
                            readerNumber, released);
                }
                case "BookCopyMarkedLost" -> {
                    // The event also carries the new state of the copy, whatever happens to the Saga.
                    replicaService.applyCopy(text(p, "copyId"), text(p, "isbn"), text(p, "status"), version(p));
                    lossService.copyMarkedLost(sagaId);
                }
                case "BookCopyMarkLostFailed" -> lossService.participantFailed(sagaId, "lms-books",
                        text(p, "errorReason"));
                case "ReaderBlocked" -> lossService.readerBlocked(sagaId, envelope.getOccurredAt());
                case "ReaderBlockFailed" -> lossService.participantFailed(sagaId, "lms-readers",
                        text(p, "errorReason"));
                default -> log.debug("Ignoring saga event {}", envelope.getEventType());
            }
        }, rejection -> {
            // Only the request is answered with a failure; a failed step after it goes to the DLQ.
            if (!CLOSURE_REQUESTED.equals(envelope.getEventType())) {
                throw rejection;
            }
            log.warn("[LENDINGS-RF2] Rejected closure of reader '{}' for saga {}: {}", readerNumber, sagaId,
                    rejection.getMessage());
            answerClosure(sagaId, readerNumber, username, new LoansVerification(false, 0, rejection.getMessage()));
        });
    }

    private void answerClosure(UUID sagaId, String readerNumber, String username, LoansVerification result) {
        RabbitmqProperties.RoutingKeys keys = rabbitmqProperties.getRoutingKeys();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", sagaId.toString());
        payload.put("readerNumber", readerNumber);
        payload.put("username", username);
        payload.put("activeLoansCount", result.activeLoansCount());
        if (!result.verified()) {
            payload.put("reason", result.reason());
        }
        String aggregateId = readerNumber.isBlank() ? sagaId.toString() : readerNumber;
        if (result.verified()) {
            outboxWriter.enqueue("Reader", aggregateId, "ReaderLoansVerified", keys.getReaderLoansVerified(), sagaId,
                    payload);
        } else {
            outboxWriter.enqueue("Reader", aggregateId, "ReaderHasActiveLoans", keys.getReaderHasActiveLoans(),
                    sagaId, payload);
        }
    }

    private static Long version(JsonNode payload) {
        JsonNode version = payload.get("version");
        return version != null && version.canConvertToLong() ? Long.valueOf(version.asLong()) : null;
    }

    private static String text(JsonNode node, String field) {
        return DomainEventParser.text(node, field);
    }
}
