package pt.psoft.g1.psoftg1.shared.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Writes domain events into outbox_events within the caller's active local database transaction.
 */
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private static final String PRODUCER_NAME = "lms-readers";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRED)
    public OutboxEvent enqueue(
            String aggregateType,
            String aggregateId,
            String eventType,
            String routingKey,
            UUID correlationId,
            Object payload) {
        return enqueue(aggregateType, aggregateId, eventType, routingKey, correlationId, payload, Instant.now());
    }

    /** For events whose occurredAt is not the moment they are written (snapshots). */
    @Transactional(propagation = Propagation.REQUIRED)
    public OutboxEvent enqueue(
            String aggregateType,
            String aggregateId,
            String eventType,
            String routingKey,
            UUID correlationId,
            Object payload,
            Instant occurredAt) {
        UUID eventId = UUID.randomUUID();
        UUID effectiveCorrelationId = correlationId != null ? correlationId : eventId;

        DomainEventEnvelope<Object> envelope = DomainEventEnvelope.builder()
                .eventId(eventId)
                .eventType(eventType)
                .eventVersion(1)
                .occurredAt(occurredAt)
                .producer(PRODUCER_NAME)
                .correlationId(effectiveCorrelationId)
                .payload(payload)
                .build();

        String jsonPayload = serializeEnvelope(envelope);

        OutboxEvent outboxEvent = new OutboxEvent(
                eventId,
                aggregateType,
                aggregateId,
                eventType,
                1,
                routingKey,
                effectiveCorrelationId,
                jsonPayload,
                Instant.now());

        return outboxEventRepository.save(outboxEvent);
    }

    private String serializeEnvelope(DomainEventEnvelope<Object> envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize domain event envelope " + envelope.getEventType(), ex);
        }
    }
}
