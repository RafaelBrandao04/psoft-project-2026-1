package pt.psoft.g1.psoftg1.shared.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A query replica found its read model empty or recovering from a MongoDB failure: the command side republishes the
 * catalogue through the Outbox. Several query replicas ask at the same time after the same failure, so requests that
 * arrive within {@code lms.catalog.snapshot.min-interval} of the last snapshot of this replica are coalesced (a
 * repeated snapshot would only be ignored by the read model, but it costs a full republication).
 */
@Component
public class CatalogSnapshotRequestConsumer {

    private static final Logger log = LoggerFactory.getLogger(CatalogSnapshotRequestConsumer.class);

    private final DomainEventParser eventParser;
    private final CatalogSnapshotService snapshotService;
    private final Duration minInterval;
    private final Clock clock;
    private final AtomicReference<Instant> lastSnapshot = new AtomicReference<>();

    @Autowired
    public CatalogSnapshotRequestConsumer(DomainEventParser eventParser, CatalogSnapshotService snapshotService,
                                          @Value("${lms.catalog.snapshot.min-interval:PT30S}") Duration minInterval) {
        this(eventParser, snapshotService, minInterval, Clock.systemUTC());
    }

    CatalogSnapshotRequestConsumer(DomainEventParser eventParser, CatalogSnapshotService snapshotService,
                                   Duration minInterval, Clock clock) {
        this.eventParser = eventParser;
        this.snapshotService = snapshotService;
        this.minInterval = minInterval;
        this.clock = clock;
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.catalog-snapshot:lms.books.command.catalog.queue}")
    public void onSnapshotRequest(Message message) {
        handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
    }

    /** Returns whether the event was a snapshot request (served now or coalesced with a recent snapshot). */
    public boolean handle(DomainEventEnvelope<?> envelope) {
        if (!CatalogEvents.CATALOG_SNAPSHOT_REQUESTED.equals(envelope.getEventType())) {
            log.info("[BOOKS] Event type '{}' is not a snapshot request", envelope.getEventType());
            return false;
        }
        Instant now = clock.instant();
        Instant last = lastSnapshot.get();
        if (last != null && now.isBefore(last.plus(minInterval))) {
            log.info("[BOOKS] Snapshot request from {} ({}) coalesced with the snapshot of {}", envelope.getProducer(),
                    envelope.getEventId(), last);
            return true;
        }
        if (!lastSnapshot.compareAndSet(last, now)) {
            // another listener thread of this replica is serving a request right now
            return true;
        }
        log.info("[BOOKS] Catalogue snapshot requested by {} ({})", envelope.getProducer(), envelope.getEventId());
        try {
            snapshotService.republishAll();
        } catch (RuntimeException ex) {
            // no snapshot was made: the retry of this message (or the next request) must not be coalesced
            lastSnapshot.compareAndSet(now, last);
            throw ex;
        }
        return true;
    }
}
