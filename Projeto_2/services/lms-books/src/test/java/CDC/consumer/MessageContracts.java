package CDC.consumer;

import au.com.dius.pact.consumer.dsl.DslPart;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What every lms-books consumer contract has in common. The metadata names the routing key as well as the content
 * type: the queues of lms-books are bound by routing key, so a producer that changes it stops delivering the event
 * as surely as one that renames a field, and the body alone would not show it.
 */
final class MessageContracts {

    static final String LMS_BOOKS = "lms-books";
    static final String LMS_BOOKS_QUERY = "lms-books-query";
    static final String LMS_READERS = "lms-readers";
    static final String LMS_LENDINGS = "lms-lendings";

    private MessageContracts() {
    }

    static Map<String, Object> metadata(String routingKey) {
        return Map.of("contentType", "application/json", "routingKey", routingKey);
    }

    /**
     * The part of the events catalogue envelope that the lms-books consumers read: eventId (idempotency), eventType
     * and payload. Fields they do not read (producer, correlationId...) are left out (Tolerant Reader).
     */
    static DslPart envelope(String eventType, Consumer<PactDslJsonBody> payload) {
        return envelope(new PactDslJsonBody(), eventType, payload);
    }

    /** For the consumers that also read occurredAt, to tell which of two events is the latest. */
    static DslPart orderedEnvelope(String eventType, Consumer<PactDslJsonBody> payload) {
        return envelope(new PactDslJsonBody()
                .stringMatcher("occurredAt", CatalogEventContract.ISO_INSTANT, "2026-12-30T10:15:30.123Z"),
                eventType, payload);
    }

    private static DslPart envelope(PactDslJsonBody body, String eventType, Consumer<PactDslJsonBody> payload) {
        body.uuid("eventId").stringValue("eventType", eventType);
        PactDslJsonBody payloadBody = body.object("payload");
        payload.accept(payloadBody);
        return payloadBody.closeObject();
    }

    /** As Spring Boot configures it (dates in ISO-8601); CatalogEventsOutboxIntegrationTest checks the real one. */
    static ObjectMapper objectMapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
    }

    static DomainEventParser parser() {
        return new DomainEventParser(objectMapper());
    }

    /** The message as the broker delivers it to a listener. */
    static Message amqpMessage(String json) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(json.getBytes(StandardCharsets.UTF_8), properties);
    }
}
