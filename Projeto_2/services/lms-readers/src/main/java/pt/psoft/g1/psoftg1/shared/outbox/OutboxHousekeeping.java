package pt.psoft.g1.psoftg1.shared.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Operational side of the Transactional Outbox: exposes the backlog (escalation signal while the broker is
 * unreachable) and purges rows that are no longer needed. FAILED rows are never purged.
 * Replicas share the database, so each one reports the same backlog: aggregate with max(), not sum().
 */
@Component
public class OutboxHousekeeping {

    private static final Logger log = LoggerFactory.getLogger(OutboxHousekeeping.class);

    private final OutboxEventRepository outboxEventRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final Duration backlogWarnAfter;
    private final Duration publishedRetention;
    private final Duration processedRetention;

    private final AtomicLong pending = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private final AtomicLong oldestPendingSeconds = new AtomicLong();

    public OutboxHousekeeping(
            OutboxEventRepository outboxEventRepository,
            ProcessedEventRepository processedEventRepository,
            MeterRegistry meterRegistry,
            @Value("${outbox.backlog.warn-after:60s}") Duration backlogWarnAfter,
            @Value("${outbox.retention.published:7d}") Duration publishedRetention,
            @Value("${outbox.retention.processed-events:30d}") Duration processedRetention) {
        this.outboxEventRepository = outboxEventRepository;
        this.processedEventRepository = processedEventRepository;
        this.backlogWarnAfter = backlogWarnAfter;
        this.publishedRetention = publishedRetention;
        this.processedRetention = processedRetention;
        Gauge.builder("outbox_backlog_pending", pending, AtomicLong::get)
                .description("Domain events waiting to be published").register(meterRegistry);
        Gauge.builder("outbox_backlog_failed", failed, AtomicLong::get)
                .description("Domain events in FAILED that need a manual redrive").register(meterRegistry);
        Gauge.builder("outbox_backlog_oldest_pending_seconds", oldestPendingSeconds, AtomicLong::get)
                .description("Age of the oldest domain event still waiting to be published").register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${outbox.backlog.interval-ms:15000}", initialDelayString = "${outbox.backlog.interval-ms:15000}")
    @Transactional(readOnly = true)
    public void refreshBacklog() {
        pending.set(outboxEventRepository.countByStatus(OutboxStatus.PENDING));
        failed.set(outboxEventRepository.countByStatus(OutboxStatus.FAILED));
        Instant oldest = outboxEventRepository.findOldestCreatedAt(OutboxStatus.PENDING);
        oldestPendingSeconds.set(oldest == null ? 0
                : Math.max(0, Duration.between(oldest, Instant.now()).toSeconds()));

        if (oldestPendingSeconds.get() >= backlogWarnAfter.toSeconds()) {
            log.error("[OUTBOX-BACKLOG] {} event(s) pending, the oldest for {} s: check RabbitMQ",
                    pending.get(), oldestPendingSeconds.get());
        }
        if (failed.get() > 0) {
            log.error("[OUTBOX-BACKLOG] {} event(s) in FAILED waiting for a manual redrive", failed.get());
        }
    }

    @Scheduled(cron = "${outbox.retention.cron:0 30 3 * * *}")
    @Transactional
    public void purgeOldRows() {
        Instant now = Instant.now();
        int published = outboxEventRepository.deletePublishedBefore(now.minus(publishedRetention));
        int processed = processedEventRepository.deleteProcessedBefore(now.minus(processedRetention));
        log.info("[OUTBOX-RETENTION] Purged {} published and {} processed event row(s)", published, processed);
    }
}
