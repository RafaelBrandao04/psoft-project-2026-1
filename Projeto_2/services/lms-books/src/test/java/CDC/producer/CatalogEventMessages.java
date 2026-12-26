package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.persistence.EntityManager;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Produces the catalogue messages exactly as the command side sends them: the real {@link CatalogEventPublisher} and
 * {@link OutboxWriter} write the outbox row, and the message is that row's body with the content type set by the
 * relay. The contract is therefore checked against the code that builds the events, not against a copy of it.
 */
final class CatalogEventMessages {

    private CatalogEventMessages() {
    }

    static MessageAndMetadata bookCreated() {
        return publish(publisher -> publisher.bookCreated(book()));
    }

    static MessageAndMetadata bookUpdated() {
        return publish(publisher -> publisher.bookUpdated(book()));
    }

    static MessageAndMetadata authorCreated() {
        return publish(publisher -> publisher.authorCreated(author()));
    }

    static MessageAndMetadata authorUpdated() {
        return publish(publisher -> publisher.authorUpdated(author()));
    }

    static MessageAndMetadata copyAdded() {
        return publish(publisher -> publisher.copyAdded(copy()));
    }

    static MessageAndMetadata copyStatusChanged() {
        BookCopy copy = copy();
        copy.lend("LEND-2026-1");
        return publish(publisher -> publisher.copyStatusChanged(copy, "LENDING_CREATED", null));
    }

    static MessageAndMetadata copyMarkedLost() {
        BookCopy copy = copy();
        UUID sagaId = UUID.fromString("7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11");
        copy.markLost(sagaId, "LEND-2026-1");
        return publish(publisher -> publisher.copyMarkedLost(copy, sagaId));
    }

    private static MessageAndMetadata publish(Consumer<CatalogEventPublisher> action) {
        // as Spring Boot configures it (dates in ISO-8601); CatalogEventsOutboxIntegrationTest checks the real one
        ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        when(repository.save(any(OutboxEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CatalogEventPublisher publisher = new CatalogEventPublisher(new OutboxWriter(repository, objectMapper),
                new RabbitmqProperties());
        ReflectionTestUtils.setField(publisher, "entityManager", mock(EntityManager.class));

        action.accept(publisher);

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        return new MessageAndMetadata(saved.getValue().getPayload().getBytes(StandardCharsets.UTF_8),
                Map.of("contentType", "application/json"));
    }

    private static Author author() {
        Author author = new Author("Ana Teresa Pereira", "Escritora portuguesa", null);
        ReflectionTestUtils.setField(author, "authorNumber", 1L);
        ReflectionTestUtils.setField(author, "version", 2L);
        return author;
    }

    private static Book book() {
        Book book = new Book("9782826012092", "O Inspetor Max", "Um cão detetive", new Genre("Infantil"),
                List.of(author()), null);
        ReflectionTestUtils.setField(book, "version", 3L);
        return book;
    }

    private static BookCopy copy() {
        BookCopy copy = new BookCopy("9782826012092", 1);
        ReflectionTestUtils.setField(copy, "version", 0L);
        return copy;
    }
}
