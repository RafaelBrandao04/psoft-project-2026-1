package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.shared.events.AuthorEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookCopyEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookEventPayload;
import pt.psoft.g1.psoftg1.shared.events.CatalogEvents;
import pt.psoft.g1.psoftg1.shared.events.FeatureReleaseEventPayload;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;

/**
 * Feeds the read model from the durable queue shared by all query replicas (competing consumers: each event is
 * handled by one replica). A malformed event goes straight to the DLQ; an unexpected error is retried and then goes
 * to the DLQ; a MongoDB that cannot be reached is not the fault of the event, which returns to the queue.
 */
@Component
@RequiredArgsConstructor
public class CatalogProjectionConsumer {

    private static final Logger log = LoggerFactory.getLogger(CatalogProjectionConsumer.class);

    private final DomainEventParser eventParser;
    private final ObjectMapper objectMapper;
    private final CatalogProjection projection;
    private final ReadModelBootstrap readModelBootstrap;

    /**
     * A MongoDB that cannot be reached returns the event to the queue at once and stops the consumption of this
     * replica ({@link CatalogProjectionListener}), so a healthy replica can apply it. Not started with the
     * application: the first successful check of the read model starts it.
     */
    @RabbitListener(id = CatalogProjectionListener.ID, autoStartup = "false",
            queues = "${lms.rabbitmq.queues.catalog-projection:lms.books.query.catalog.queue}")
    public void onCatalogEventMessage(Message message) {
        try {
            handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
        } catch (DataAccessResourceFailureException ex) {
            readModelBootstrap.markFailure();
            throw new ImmediateRequeueAmqpException("Read model unavailable", ex);
        }
    }

    /** Returns whether the read model changed. */
    public boolean handle(DomainEventEnvelope<JsonNode> envelope) {
        boolean applied = switch (envelope.getEventType()) {
            case CatalogEvents.BOOK_CREATED, CatalogEvents.BOOK_UPDATED ->
                    projection.applyBook(read(envelope, BookEventPayload.class));
            case CatalogEvents.AUTHOR_CREATED, CatalogEvents.AUTHOR_UPDATED ->
                    projection.applyAuthor(read(envelope, AuthorEventPayload.class));
            case CatalogEvents.BOOK_COPY_ADDED, CatalogEvents.BOOK_COPY_STATUS_CHANGED,
                    CatalogEvents.BOOK_COPY_MARKED_LOST ->
                    projection.applyCopy(read(envelope, BookCopyEventPayload.class));
            case CatalogEvents.FEATURE_RELEASE_CHANGED ->
                    projection.applyFeatureRelease(read(envelope, FeatureReleaseEventPayload.class));
            default -> {
                log.info("[BOOKS-QUERY] Event type '{}' does not change the read model", envelope.getEventType());
                yield false;
            }
        };
        if (!applied) {
            log.debug("[BOOKS-QUERY] {} {} not newer than the read model: ignored", envelope.getEventType(),
                    envelope.getEventId());
        }
        return applied;
    }

    private <T> T read(DomainEventEnvelope<JsonNode> envelope, Class<T> type) {
        try {
            return objectMapper.treeToValue(envelope.getPayload(), type);
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid payload for " + envelope.getEventType() + " "
                    + envelope.getEventId(), ex);
        }
    }
}
