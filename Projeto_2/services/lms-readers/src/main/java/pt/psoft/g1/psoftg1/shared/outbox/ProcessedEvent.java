package pt.psoft.g1.psoftg1.shared.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Idempotency log for consumed domain events (TM-04 / Saga Rule #8).
 */
@Entity
@Table(name = "processed_events")
@Getter
public class ProcessedEvent {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "consumer_name", nullable = false, length = 100)
    private String consumerName;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private Instant processedAt;

    protected ProcessedEvent() {
        // for ORM only
    }

    public ProcessedEvent(UUID eventId, String eventType, String consumerName, Instant processedAt) {
        this.eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.consumerName = Objects.requireNonNull(consumerName, "consumerName must not be null");
        this.processedAt = processedAt != null ? processedAt : Instant.now();
    }
}
