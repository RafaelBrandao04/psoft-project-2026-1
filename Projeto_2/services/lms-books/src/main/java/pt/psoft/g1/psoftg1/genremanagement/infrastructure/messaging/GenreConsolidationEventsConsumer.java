package pt.psoft.g1.psoftg1.genremanagement.infrastructure.messaging;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

/**
 * Consumes the lms-readers replies of the RF1 Saga. Each event is claimed in processed_events in the same local
 * transaction as its effect, so a redelivery (at-least-once) has no second effect.
 */
@Component
@RequiredArgsConstructor
public class GenreConsolidationEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(GenreConsolidationEventsConsumer.class);

    static final String CONSUMER_NAME = "lms-books.sagas";
    static final String READERS_UPDATED = "GenreConsolidationReadersUpdated";
    static final String READERS_FAILED = "GenreConsolidationReadersFailed";

    private final DomainEventParser eventParser;
    private final IdempotentEventProcessor eventProcessor;
    private final GenreConsolidationService consolidationService;

    @RabbitListener(queues = "${lms.rabbitmq.queues.sagas:lms.books.sagas.queue}")
    public void onSagaEventMessage(Message message) {
        handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
    }

    /** Returns false when the event was a duplicate and therefore had no effect. */
    public boolean handle(DomainEventEnvelope<JsonNode> envelope) {
        UUID sagaId = eventParser.sagaIdOf(envelope);
        JsonNode payload = envelope.getPayload();
        return eventProcessor.process(envelope, CONSUMER_NAME, () -> {
            switch (envelope.getEventType()) {
                case READERS_UPDATED ->
                        consolidationService.onReadersUpdated(sagaId, payload.path("updatedReadersCount").asInt(0));
                case READERS_FAILED ->
                        consolidationService.onReadersFailed(sagaId, DomainEventParser.text(payload, "errorReason"));
                default -> log.info("[BOOKS-RF1] Event type '{}' is not handled by {}",
                        envelope.getEventType(), CONSUMER_NAME);
            }
        });
    }
}
