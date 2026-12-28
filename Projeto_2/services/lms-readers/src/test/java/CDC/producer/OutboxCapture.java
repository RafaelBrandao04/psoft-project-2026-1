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
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Runs real production code that enqueues events into the outbox and returns one of them with the exact JSON body,
 * content type and routing key that OutboxRelay publishes to RabbitMQ.
 */
final class OutboxCapture {

    private OutboxCapture() {
    }

    static MessageAndMetadata single(Consumer<OutboxWriter> action) {
        List<OutboxEvent> events = capture(action);
        assertEquals(1, events.size(), "events enqueued");
        return message(events.get(0));
    }

    /** For actions that enqueue several events: returns the only one of the given type. */
    static MessageAndMetadata ofType(String eventType, Consumer<OutboxWriter> action) {
        List<OutboxEvent> events = capture(action).stream()
                .filter(event -> eventType.equals(event.getEventType())).toList();
        assertEquals(1, events.size(), eventType + " events enqueued");
        return message(events.get(0));
    }

    private static List<OutboxEvent> capture(Consumer<OutboxWriter> action) {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        when(repository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        action.accept(new OutboxWriter(repository, objectMapper()));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository, atLeastOnce()).save(saved.capture());
        return saved.getAllValues();
    }

    private static MessageAndMetadata message(OutboxEvent event) {
        return new MessageAndMetadata(event.getPayload().getBytes(StandardCharsets.UTF_8),
                Map.of("contentType", "application/json", "routingKey", event.getRoutingKey()));
    }

    static ObjectMapper objectMapper() {
        return Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
    }
}
