package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import jakarta.persistence.EntityManager;
import org.springframework.test.util.ReflectionTestUtils;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.Mockito.mock;

/**
 * Produces the catalogue messages exactly as the command side sends them: the real {@link CatalogEventPublisher}
 * writes the outbox row and {@link OutboxCapture} turns it into the message the relay sends.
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
        copy.lend("LEND-2026-1", java.time.Instant.parse("2026-12-30T10:00:00Z"));
        return publish(publisher -> publisher.copyStatusChanged(copy, "LENDING_CREATED", null));
    }

    static MessageAndMetadata copyMarkedLost() {
        BookCopy copy = copy();
        UUID sagaId = UUID.fromString("7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11");
        copy.markLost(sagaId, "LEND-2026-1");
        return publish(publisher -> publisher.copyMarkedLost(copy, sagaId));
    }

    static MessageAndMetadata featureReleaseChanged() {
        Instant at = Instant.parse("2026-12-28T10:00:00Z");
        FeatureRelease release = FeatureRelease.off("related-books", at);
        release.change(ReleaseStage.BETA, List.of("maria@gmail.com"), List.of("joao@gmail.com"), "maria@gmail.com",
                "beta for the invited readers", at);
        ReflectionTestUtils.setField(release, "version", 1L);
        return publish(publisher -> publisher.featureReleaseChanged(release));
    }

    private static MessageAndMetadata publish(Consumer<CatalogEventPublisher> action) {
        return OutboxCapture.single(writer -> {
            CatalogEventPublisher publisher = new CatalogEventPublisher(writer, new RabbitmqProperties());
            ReflectionTestUtils.setField(publisher, "entityManager", mock(EntityManager.class));
            action.accept(publisher);
        });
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
