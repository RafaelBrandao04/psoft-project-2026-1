package pt.psoft.g1.psoftg1.catalogquery.projection;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.shared.events.LibraryActivityEvents;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

/**
 * Lendings and reader interests for the statistics and the suggestions. Same delivery rules as
 * {@link CatalogProjectionConsumer}, on a queue of its own: during an update, replicas of the previous version still
 * take events from the catalogue queue and would discard types they do not know.
 */
@Component
@RequiredArgsConstructor
public class LibraryActivityConsumer {

    private static final Logger log = LoggerFactory.getLogger(LibraryActivityConsumer.class);

    private final DomainEventParser eventParser;
    private final LibraryActivityProjection projection;
    private final ReadModelBootstrap readModelBootstrap;

    @RabbitListener(id = CatalogProjectionListener.ACTIVITY_ID, autoStartup = "false",
            queues = "${lms.rabbitmq.queues.activity-projection:lms.books.query.activity.queue}")
    public void onActivityMessage(Message message) {
        try {
            handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
        } catch (DataAccessResourceFailureException ex) {
            readModelBootstrap.markFailure();
            throw new ImmediateRequeueAmqpException("Read model unavailable", ex);
        }
    }

    public void handle(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        switch (envelope.getEventType()) {
            case LibraryActivityEvents.LENDING_CREATED -> projection.lendingStarted(text(payload, "lendingNumber"),
                    text(payload, "isbn"), text(payload, "startDate"));
            case LibraryActivityEvents.LENDING_RETURNED -> projection.lendingReturned(text(payload, "lendingNumber"),
                    text(payload, "isbn"), text(payload, "returnedDate"));
            case LibraryActivityEvents.LENDING_HISTORY_SNAPSHOT -> projection.lendingHistory(payload);
            case LibraryActivityEvents.READER_REGISTERED, LibraryActivityEvents.READER_UPDATED ->
                    projection.readerInterests(payload);
            case LibraryActivityEvents.GENRE_CONSOLIDATED -> projection.genreConsolidated(
                    text(payload, "sourceGenre"), text(payload, "targetGenre"));
            default -> log.info("[BOOKS-QUERY] Event type '{}' does not change the statistics",
                    envelope.getEventType());
        }
    }

    private static String text(JsonNode payload, String field) {
        return payload.path(field).asText(null);
    }
}
