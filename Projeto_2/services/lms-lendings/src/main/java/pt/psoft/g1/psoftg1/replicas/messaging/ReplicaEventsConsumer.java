package pt.psoft.g1.psoftg1.replicas.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.replicas.services.ReplicaService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

/**
 * Feeds the local replicas from the events of lms-books (books, copies) and lms-readers (readers). Events of other
 * types on these queues are acknowledged and ignored (Tolerant Reader).
 */
@Component
@RequiredArgsConstructor
public class ReplicaEventsConsumer {

    static final String CATALOG_CONSUMER = "lms-lendings.catalog";
    static final String READERS_CONSUMER = "lms-lendings.readers";

    private static final Logger log = LoggerFactory.getLogger(ReplicaEventsConsumer.class);

    private final IdempotentEventProcessor eventProcessor;
    private final DomainEventParser eventParser;
    private final ReplicaService replicaService;

    @RabbitListener(queues = "${lms.rabbitmq.queues.catalog:lms.lendings.catalog.queue}")
    public void onCatalogMessage(String rawJson) {
        handleCatalogEvent(eventParser.parse(rawJson));
    }

    public boolean handleCatalogEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode p = envelope.getPayload();
        return eventProcessor.process(envelope, CATALOG_CONSUMER, () -> {
            switch (envelope.getEventType()) {
                case "BOOK_CREATED", "BOOK_UPDATED" -> replicaService.applyBook(text(p, "isbn"), text(p, "title"),
                        nullable(text(p, "genre")), version(p));
                case "BookCopyAdded", "BookCopyStatusChanged" -> replicaService.applyCopy(text(p, "copyId"),
                        text(p, "isbn"), text(p, "status"), version(p));
                default -> log.debug("Ignoring catalogue event {}", envelope.getEventType());
            }
        });
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.readers:lms.lendings.readers.queue}")
    public void onReaderMessage(String rawJson) {
        handleReaderEvent(eventParser.parse(rawJson));
    }

    public boolean handleReaderEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode p = envelope.getPayload();
        return eventProcessor.process(envelope, READERS_CONSUMER, () -> {
            switch (envelope.getEventType()) {
                case "ReaderRegistered", "ReaderUpdated" -> replicaService.applyReader(text(p, "readerNumber"),
                        nullable(text(p, "username")), nullable(text(p, "fullName")),
                        nullable(text(p, "membershipStatus")),
                        p.path("blockedForLending").asBoolean(false), envelope.getOccurredAt());
                default -> log.debug("Ignoring reader event {}", envelope.getEventType());
            }
        });
    }

    private static Long version(JsonNode payload) {
        JsonNode version = payload.get("version");
        if (version == null || version.isNull()) {
            return null;
        }
        if (!version.canConvertToLong()) {
            throw new IllegalArgumentException("Invalid version: " + version);
        }
        return version.asLong();
    }

    private static String nullable(String value) {
        return value.isBlank() ? null : value;
    }

    private static String text(JsonNode node, String field) {
        return DomainEventParser.text(node, field);
    }
}
