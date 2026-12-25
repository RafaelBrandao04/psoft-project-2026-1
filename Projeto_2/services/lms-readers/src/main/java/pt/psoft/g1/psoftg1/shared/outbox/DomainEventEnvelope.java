package pt.psoft.g1.psoftg1.shared.outbox;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Canonical Domain Event envelope (ISSUE-04 / domain-events-catalog.md).
 * Configured with @JsonIgnoreProperties(ignoreUnknown = true) to enforce Tolerant Reader (ASR-COMPAT).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DomainEventEnvelope<T> {
    private UUID eventId;
    private String eventType;
    private int eventVersion;
    private Instant occurredAt;
    private String producer;
    private UUID correlationId;
    private T payload;
}
