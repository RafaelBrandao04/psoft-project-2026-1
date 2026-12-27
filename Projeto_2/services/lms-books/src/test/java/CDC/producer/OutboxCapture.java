package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Runs code that writes one event to the outbox and returns that event as OutboxRelay sends it: the row's body, the
 * content type the relay sets and the routing key of the row. The contracts are therefore checked against the code
 * that builds the events, not against a copy of it.
 */
final class OutboxCapture {

    private OutboxCapture() {
    }

    static MessageAndMetadata single(Consumer<OutboxWriter> action) {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        when(repository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        action.accept(new OutboxWriter(repository, objectMapper()));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        OutboxEvent event = saved.getValue();
        return new MessageAndMetadata(event.getPayload().getBytes(StandardCharsets.UTF_8),
                Map.of("contentType", "application/json", "routingKey", event.getRoutingKey()));
    }

    /** As Spring Boot configures it (dates in ISO-8601); CatalogEventsOutboxIntegrationTest checks the real one. */
    static ObjectMapper objectMapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
    }
}
