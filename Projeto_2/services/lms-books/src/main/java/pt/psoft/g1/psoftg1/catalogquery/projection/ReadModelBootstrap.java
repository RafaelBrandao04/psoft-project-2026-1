package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.events.CatalogEvents;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Catalogue events are not kept for consumers that did not exist when they were published, so a replica that starts
 * with an empty read model asks the command side for a snapshot (CatalogSnapshotRequested). Only a request, with no
 * state: if it is lost, the next start (or POST /api/admin/catalog/republish) asks again.
 */
@Component
@RequiredArgsConstructor
public class ReadModelBootstrap {

    private static final Logger log = LoggerFactory.getLogger(ReadModelBootstrap.class);
    static final String PRODUCER = "lms-books-query";

    private final MongoTemplate mongo;
    private final RabbitTemplate rabbitTemplate;
    private final RabbitmqProperties props;
    private final ObjectMapper objectMapper;

    @EventListener(ApplicationReadyEvent.class)
    public void requestSnapshotIfEmpty() {
        try {
            if (mongo.estimatedCount(BookDocument.class) > 0 || mongo.estimatedCount(AuthorDocument.class) > 0) {
                return;
            }
            requestSnapshot();
        } catch (DataAccessException | AmqpException ex) {
            log.warn("[BOOKS-QUERY] Could not request a catalogue snapshot: {}", ex.getMessage());
        }
    }

    void requestSnapshot() {
        UUID eventId = UUID.randomUUID();
        DomainEventEnvelope<Map<String, Object>> envelope = DomainEventEnvelope.<Map<String, Object>>builder()
                .eventId(eventId).eventType(CatalogEvents.CATALOG_SNAPSHOT_REQUESTED).eventVersion(1)
                .occurredAt(Instant.now()).producer(PRODUCER).correlationId(eventId)
                .payload(Map.of("reason", "EMPTY_READ_MODEL")).build();
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setMessageId(eventId.toString());
        properties.setType(CatalogEvents.CATALOG_SNAPSHOT_REQUESTED);
        rabbitTemplate.send(props.getExchange(), props.getRoutingKeys().getCatalogSnapshotRequested(),
                new Message(json(envelope).getBytes(StandardCharsets.UTF_8), properties));
        log.info("[BOOKS-QUERY] Read model is empty: catalogue snapshot requested ({})", eventId);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialise the snapshot request", ex);
        }
    }
}
