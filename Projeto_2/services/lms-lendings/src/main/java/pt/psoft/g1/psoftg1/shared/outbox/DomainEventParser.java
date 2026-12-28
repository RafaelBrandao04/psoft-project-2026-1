package pt.psoft.g1.psoftg1.shared.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.UUID;

/**
 * Reads the domain event envelope. A message that is not a valid envelope raises IllegalArgumentException, which the
 * listener configuration sends to the DLQ without retrying: it is never dropped silently.
 */
@Component
@RequiredArgsConstructor
public class DomainEventParser {

    private final ObjectMapper objectMapper;

    public DomainEventEnvelope<JsonNode> parse(String rawJson) {
        DomainEventEnvelope<JsonNode> envelope;
        try {
            envelope = objectMapper.readValue(rawJson == null ? "" : rawJson, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Failed to deserialize domain event envelope", ex);
        }
        if (envelope == null || envelope.getEventId() == null || envelope.getEventType() == null
                || envelope.getPayload() == null) {
            throw new IllegalArgumentException("Domain event envelope requires eventId, eventType and payload");
        }
        return envelope;
    }

    public UUID sagaIdOf(DomainEventEnvelope<JsonNode> envelope) {
        String sagaId = text(envelope.getPayload(), "sagaId");
        if (!sagaId.isBlank()) {
            return UUID.fromString(sagaId);
        }
        return envelope.getCorrelationId() != null ? envelope.getCorrelationId() : envelope.getEventId();
    }

    /** ISO date, or null when the field is absent. An invalid date is a malformed message. */
    public static LocalDate date(JsonNode node, String field) {
        String value = text(node, field);
        try {
            return value.isBlank() ? null : LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date in field " + field + ": " + value, ex);
        }
    }

    public static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : "";
    }
}
