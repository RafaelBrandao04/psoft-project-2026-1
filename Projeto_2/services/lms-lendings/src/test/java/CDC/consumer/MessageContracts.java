package CDC.consumer;

import au.com.dius.pact.consumer.dsl.DslPart;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * Shared helpers for lms-lendings consumer-driven contracts (Pact V4 Asynchronous Messages).
 * Follows the repository CDC conventions (domain-events-catalog.md, section 4):
 * - Interaction description: "a(n) <eventType> event"
 * - Metadata includes both contentType and routingKey
 * - Tolerant Reader: consumers require only eventId, eventType, occurredAt (when read) and payload fields they read.
 */
final class MessageContracts {

    static final String LMS_BOOKS = "lms-books";
    static final String LMS_BOOKS_QUERY = "lms-books-query";
    static final String LMS_READERS = "lms-readers";
    static final String LMS_AUTHNUSERS = "lms-authnusers";
    static final String LMS_LENDINGS = "lms-lendings";

    static final String ISO_INSTANT_REGEX = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z$";
    static final String ISO_DATE_REGEX = "^\\d{4}-\\d{2}-\\d{2}$";

    private MessageContracts() {
    }

    static Map<String, Object> metadata(String routingKey) {
        return Map.of("contentType", "application/json", "routingKey", routingKey);
    }

    static DslPart envelope(String eventType, Consumer<PactDslJsonBody> payload) {
        PactDslJsonBody body = new PactDslJsonBody()
                .uuid("eventId")
                .stringValue("eventType", eventType);
        PactDslJsonBody payloadBody = body.object("payload");
        payload.accept(payloadBody);
        return payloadBody.closeObject();
    }

    static DslPart envelopeWithOccurredAt(String eventType, String exampleOccurredAt,
            Consumer<PactDslJsonBody> payload) {
        PactDslJsonBody body = new PactDslJsonBody()
                .uuid("eventId")
                .stringValue("eventType", eventType)
                .stringMatcher("occurredAt", ISO_INSTANT_REGEX, exampleOccurredAt);
        PactDslJsonBody payloadBody = body.object("payload");
        payload.accept(payloadBody);
        return payloadBody.closeObject();
    }

    static ObjectMapper objectMapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
    }

    static DomainEventParser parser() {
        return new DomainEventParser(objectMapper());
    }

    /** Stubs IdempotentEventProcessor to run the listener action immediately without a database transaction. */
    @SuppressWarnings("unchecked")
    static IdempotentEventProcessor passThroughProcessor() {
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class));
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class),
                any(Consumer.class));
        return processor;
    }
}
