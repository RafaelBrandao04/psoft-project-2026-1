package CDC.consumer;

import au.com.dius.pact.consumer.dsl.DslPart;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslJsonRootValue;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjection;
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjectionConsumer;
import pt.psoft.g1.psoftg1.catalogquery.projection.ReadModelBootstrap;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * What the query side needs from each catalogue event: the envelope of the events catalogue and, in the payload, the
 * key, the version and the fields of the read model. Fields it does not read (photo, reason, sagaId...) are left out
 * on purpose, so the producer can change them without breaking this consumer (Tolerant Reader).
 */
final class CatalogEventContract {

    static final String CONSUMER = "lms-books-query";
    static final String PROVIDER = "lms-books-catalog-events";
    static final Map<String, Object> METADATA = Map.of("contentType", "application/json");

    private static final String ISO_INSTANT = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$";

    private CatalogEventContract() {
    }

    static DslPart envelope(String eventType, Consumer<PactDslJsonBody> payload) {
        PactDslJsonBody body = new PactDslJsonBody()
                .uuid("eventId")
                .stringValue("eventType", eventType)
                .integerType("eventVersion", 1)
                .stringMatcher("occurredAt", ISO_INSTANT, "2026-12-26T10:15:30.123Z")
                .stringValue("producer", "lms-books")
                .uuid("correlationId");
        PactDslJsonBody payloadBody = body.object("payload");
        payload.accept(payloadBody);
        return payloadBody.closeObject();
    }

    static void book(PactDslJsonBody payload) {
        payload.stringType("isbn", "9782826012092")
                .stringType("title", "O Inspetor Max")
                .stringType("description", "Um cão detetive")
                .stringType("genre", "Infantil")
                .eachLike("authorIds", PactDslJsonRootValue.integerType(1L))
                .minArrayLike("authors", 1)
                    .integerType("authorNumber", 1L)
                    .stringType("name", "Ana Teresa Pereira")
                    .closeObject()
                .closeArray();
        payload.integerType("version", 3L);
    }

    static void author(PactDslJsonBody payload) {
        payload.integerType("authorNumber", 1L)
                .stringType("name", "Ana Teresa Pereira")
                .stringType("bio", "Escritora portuguesa")
                .integerType("version", 2L);
    }

    static void copy(PactDslJsonBody payload, String status) {
        payload.stringType("isbn", "9782826012092")
                .stringMatcher("copyId", "^COPY-.+-\\d{2,}$", "COPY-9782826012092-01")
                .stringMatcher("status", "^(AVAILABLE|LENT|LOST)$", status)
                .integerType("version", 0L);
    }

    /** The real consumer of the query side over a mocked read model: what is checked is reading the message. */
    static CatalogProjectionConsumer consumer(CatalogProjection projection) {
        // as Spring Boot configures it (dates in ISO-8601); CatalogEventsOutboxIntegrationTest checks the real one
        ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        when(projection.applyBook(any())).thenReturn(true);
        when(projection.applyAuthor(any())).thenReturn(true);
        when(projection.applyCopy(any())).thenReturn(true);
        return new CatalogProjectionConsumer(new DomainEventParser(objectMapper), objectMapper, projection,
                mock(ReadModelBootstrap.class));
    }

    static CatalogProjection projection() {
        return mock(CatalogProjection.class);
    }

    static Message amqpMessage(String json) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(json.getBytes(StandardCharsets.UTF_8), properties);
    }
}
