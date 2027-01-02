package pt.psoft.g1.psoftg1.lendingmanagement.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingHistoryService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The query side of lms-books has no lending history: publish it. Its replicas ask at the same time, so the requests
 * that arrive within {@code lms.lending-history.min-interval} of the last one served here are coalesced (repeating the
 * history changes nothing, but costs a full publication).
 * <p>
 * While this service is down the requests pile up in its queue. Those made before the last publication started are
 * already answered by it, however long it took, so a backlog costs one publication per replica.
 */
@Component
public class LibrarySnapshotRequestConsumer {

    static final String LIBRARY_SNAPSHOT_REQUESTED = "LibrarySnapshotRequested";

    private static final Logger log = LoggerFactory.getLogger(LibrarySnapshotRequestConsumer.class);

    private final DomainEventParser eventParser;
    private final LendingHistoryService historyService;
    private final Duration minInterval;
    private final Clock clock;
    private final AtomicReference<Instant> lastServed = new AtomicReference<>();

    @Autowired
    public LibrarySnapshotRequestConsumer(DomainEventParser eventParser, LendingHistoryService historyService,
            @Value("${lms.lending-history.min-interval:PT30S}") Duration minInterval) {
        this(eventParser, historyService, minInterval, Clock.systemUTC());
    }

    LibrarySnapshotRequestConsumer(DomainEventParser eventParser, LendingHistoryService historyService,
            Duration minInterval, Clock clock) {
        this.eventParser = eventParser;
        this.historyService = historyService;
        this.minInterval = minInterval;
        this.clock = clock;
    }

    @RabbitListener(queues = "${lms.rabbitmq.queues.snapshots:lms.lendings.snapshots.queue}")
    public void onSnapshotRequest(String message) {
        DomainEventEnvelope<?> envelope = eventParser.parse(message);
        if (!LIBRARY_SNAPSHOT_REQUESTED.equals(envelope.getEventType())) {
            log.info("[LENDINGS] Event type '{}' is not a snapshot request", envelope.getEventType());
            return;
        }
        Instant now = clock.instant();
        Instant last = lastServed.get();
        if (last != null && now.isBefore(last.plus(minInterval))) {
            log.info("[LENDINGS] Snapshot request {} coalesced with the one of {}", envelope.getEventId(), last);
            return;
        }
        if (last != null && envelope.getOccurredAt() != null && !envelope.getOccurredAt().isAfter(last)) {
            log.info("[LENDINGS] Snapshot request {} of {} already answered by the publication of {}",
                    envelope.getEventId(), envelope.getOccurredAt(), last);
            return;
        }
        if (!lastServed.compareAndSet(last, now)) {
            // another listener thread of this replica is serving a request right now
            return;
        }
        try {
            historyService.publishAll();
        } catch (RuntimeException ex) {
            // the history is incomplete: the redelivery of this request must not be coalesced
            lastServed.compareAndSet(now, last);
            throw ex;
        }
    }
}
