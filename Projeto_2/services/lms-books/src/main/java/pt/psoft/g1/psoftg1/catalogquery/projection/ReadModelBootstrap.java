package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelIndexes;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.events.CatalogEvents;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Rebuilds the read model from the command side (CatalogSnapshotRequested) whenever it may have lost data:
 * <ul>
 *     <li>it is empty: first start, or MongoDB came back without its data while the replica kept running. Asked at
 *     start and then at most once per {@code lms.read-model.empty-retry} while it stays empty;</li>
 *     <li>it failed: MongoDB could not be reached by a periodic check or by the projection. The events waited in the
 *     queue, but MongoDB may have come back without its last writes (or without any), so the first successful check
 *     asks for one snapshot, which republishes the current state of every aggregate (the version rule ignores what
 *     is already there).</li>
 * </ul>
 * The same checks decide whether this replica consumes events ({@link CatalogProjectionListener}).
 * <p>
 * Only a request, with no state on the command side: if it is lost, the next check asks again. The indexes are
 * created again before asking, because a MongoDB that comes back empty also lost them.
 */
@Component
public class ReadModelBootstrap {

    private static final Logger log = LoggerFactory.getLogger(ReadModelBootstrap.class);
    static final String PRODUCER = "lms-books-query";
    static final String EMPTY_READ_MODEL = "EMPTY_READ_MODEL";
    static final String READ_MODEL_RECOVERED = "READ_MODEL_RECOVERED";

    private final MongoTemplate mongo;
    private final RabbitTemplate rabbitTemplate;
    private final RabbitmqProperties props;
    private final ObjectMapper objectMapper;
    private final ReadModelIndexes indexes;
    private final CatalogProjectionListener listener;
    private final Duration emptyRetry;
    private final Clock clock;

    private final AtomicBoolean failedSinceLastRequest = new AtomicBoolean();
    private volatile Instant lastEmptyRequest;

    @Autowired
    public ReadModelBootstrap(MongoTemplate mongo, RabbitTemplate rabbitTemplate, RabbitmqProperties props,
                              ObjectMapper objectMapper, ReadModelIndexes indexes,
                              CatalogProjectionListener listener,
                              @Value("${lms.read-model.empty-retry:PT1M}") Duration emptyRetry) {
        this(mongo, rabbitTemplate, props, objectMapper, indexes, listener, emptyRetry, Clock.systemUTC());
    }

    ReadModelBootstrap(MongoTemplate mongo, RabbitTemplate rabbitTemplate, RabbitmqProperties props,
                       ObjectMapper objectMapper, ReadModelIndexes indexes,
                       CatalogProjectionListener listener, Duration emptyRetry, Clock clock) {
        this.mongo = mongo;
        this.rabbitTemplate = rabbitTemplate;
        this.props = props;
        this.objectMapper = objectMapper;
        this.indexes = indexes;
        this.listener = listener;
        this.emptyRetry = emptyRetry;
        this.clock = clock;
    }

    /** At start: asks at once if the read model is empty. */
    @EventListener(ApplicationReadyEvent.class)
    public void requestSnapshotIfEmpty() {
        check(true);
    }

    @Scheduled(fixedDelayString = "${lms.read-model.check-interval:PT10S}",
            initialDelayString = "${lms.read-model.check-interval:PT10S}")
    public void checkReadModel() {
        check(false);
    }

    /** The read model could not be reached: stops consuming. The next successful check resumes and rebuilds. */
    public void markFailure() {
        listener.pause();
        if (failedSinceLastRequest.compareAndSet(false, true)) {
            log.warn("[BOOKS-QUERY] Read model unavailable: a snapshot is requested when it is back");
        }
    }

    boolean failedSinceLastRequest() {
        return failedSinceLastRequest.get();
    }

    private void check(boolean atStart) {
        String reason;
        try {
            boolean empty = mongo.estimatedCount(BookDocument.class) == 0
                    && mongo.estimatedCount(AuthorDocument.class) == 0;
            if (failedSinceLastRequest.get()) {
                reason = READ_MODEL_RECOVERED;
            } else if (empty && (atStart || emptyRetryDue())) {
                reason = EMPTY_READ_MODEL;
            } else {
                listener.resume();
                return;
            }
            // before the events: a MongoDB that comes back empty also lost its indexes
            indexes.ensureIndexes();
        } catch (DataAccessException ex) {
            markFailure();
            return;
        }
        listener.resume();
        try {
            requestSnapshot(reason);
            failedSinceLastRequest.set(false);
            lastEmptyRequest = clock.instant();
        } catch (AmqpException ex) {
            // the flags stay as they were, so the next check asks again
            log.warn("[BOOKS-QUERY] Could not request a catalogue snapshot: {}", ex.getMessage());
        }
    }

    private boolean emptyRetryDue() {
        Instant last = lastEmptyRequest;
        return last == null || !clock.instant().isBefore(last.plus(emptyRetry));
    }

    void requestSnapshot(String reason) {
        UUID eventId = UUID.randomUUID();
        DomainEventEnvelope<Map<String, Object>> envelope = DomainEventEnvelope.<Map<String, Object>>builder()
                .eventId(eventId).eventType(CatalogEvents.CATALOG_SNAPSHOT_REQUESTED).eventVersion(1)
                .occurredAt(clock.instant()).producer(PRODUCER).correlationId(eventId)
                .payload(Map.of("reason", reason)).build();
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setMessageId(eventId.toString());
        properties.setType(CatalogEvents.CATALOG_SNAPSHOT_REQUESTED);
        rabbitTemplate.send(props.getExchange(), props.getRoutingKeys().getCatalogSnapshotRequested(),
                new Message(json(envelope).getBytes(StandardCharsets.UTF_8), properties));
        log.info("[BOOKS-QUERY] Catalogue snapshot requested: {} ({})", reason, eventId);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialise the snapshot request", ex);
        }
    }
}
