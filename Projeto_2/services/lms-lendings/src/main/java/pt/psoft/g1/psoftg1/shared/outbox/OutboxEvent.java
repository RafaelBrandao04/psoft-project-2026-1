package pt.psoft.g1.psoftg1.shared.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Transactional Outbox entity (TM-04 / ISSUE-04).
 * Uses backend-generated UUID primary keys (Saga Rule #9).
 */
@Entity
@Table(
    name = "outbox_events",
    indexes = {
        @Index(name = "idx_outbox_pending", columnList = "status, next_attempt_at, created_at")
    }
)
@Getter
public class OutboxEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 64)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 128)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private int eventVersion;

    @Column(name = "routing_key", nullable = false, length = 128)
    private String routingKey;

    @Column(name = "correlation_id")
    private UUID correlationId;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    protected OutboxEvent() {
        // for ORM only
    }

    public OutboxEvent(
            UUID id,
            String aggregateType,
            String aggregateId,
            String eventType,
            int eventVersion,
            String routingKey,
            UUID correlationId,
            String payload,
            Instant now) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.aggregateType = Objects.requireNonNull(aggregateType, "aggregateType must not be null");
        this.aggregateId = Objects.requireNonNull(aggregateId, "aggregateId must not be null");
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.eventVersion = eventVersion > 0 ? eventVersion : 1;
        this.routingKey = Objects.requireNonNull(routingKey, "routingKey must not be null");
        this.correlationId = correlationId;
        this.payload = Objects.requireNonNull(payload, "payload must not be null");
        this.status = OutboxStatus.PENDING;
        this.retryCount = 0;
        Instant created = now != null ? now : Instant.now();
        this.createdAt = created;
        this.nextAttemptAt = created;
    }

    public void markPublished(Instant now) {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = now != null ? now : Instant.now();
        this.lastError = null;
    }

    /**
     * Records a transient publishing failure with bounded exponential backoff.
     * Once retryCount reaches maxRetries, escalates the event to FAILED (no infinite retries — Saga Rule #7).
     */
    public boolean recordFailure(String errorMessage, int maxRetries, long baseBackoffSeconds, Instant now) {
        this.retryCount++;
        this.lastError = errorMessage != null ? errorMessage : "Unknown publishing error";
        Instant reference = now != null ? now : Instant.now();

        if (this.retryCount >= maxRetries) {
            this.status = OutboxStatus.FAILED;
            return true;
        }

        long backoffSeconds = baseBackoffSeconds * (1L << Math.min(this.retryCount - 1, 10));
        this.nextAttemptAt = reference.plusSeconds(backoffSeconds);
        return false;
    }
}
