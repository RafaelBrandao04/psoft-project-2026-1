package pt.psoft.g1.psoftg1;

import com.fasterxml.jackson.databind.JsonNode;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Test data shared by the integration tests. */
public final class TestData {

    private TestData() {
    }

    /** A valid ISBN-13 (979 prefix, correct check digit), different in each call. */
    public static String randomIsbn13() {
        StringBuilder digits = new StringBuilder("979");
        for (int i = 0; i < 9; i++) {
            digits.append(ThreadLocalRandom.current().nextInt(10));
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = digits.charAt(i) - '0';
            sum += i % 2 == 0 ? digit : digit * 3;
        }
        return digits.append((10 - sum % 10) % 10).toString();
    }

    /** An event of another service, as its listener receives it. */
    public static DomainEventEnvelope<JsonNode> event(String type, String producer, UUID correlationId,
            JsonNode payload) {
        UUID eventId = UUID.randomUUID();
        return DomainEventEnvelope.<JsonNode>builder()
                .eventId(eventId)
                .eventType(type)
                .eventVersion(1)
                .occurredAt(Instant.now())
                .producer(producer)
                .correlationId(correlationId != null ? correlationId : eventId)
                .payload(payload)
                .build();
    }
}
