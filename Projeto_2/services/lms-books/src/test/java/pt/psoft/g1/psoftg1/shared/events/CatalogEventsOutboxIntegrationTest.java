package pt.psoft.g1.psoftg1.shared.events;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import pt.psoft.g1.psoftg1.TestData;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.services.AuthorService;
import pt.psoft.g1.psoftg1.authormanagement.services.CreateAuthorRequest;
import pt.psoft.g1.psoftg1.authormanagement.services.UpdateAuthorRequest;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.services.BookService;
import pt.psoft.g1.psoftg1.bookmanagement.services.CreateBookRequest;
import pt.psoft.g1.psoftg1.bookmanagement.services.UpdateBookRequest;
import pt.psoft.g1.psoftg1.featurerelease.repositories.FeatureReleaseRepository;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.services.BookCopyService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxStatus;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The catalogue events leave lms-books only through the Outbox, written in the transaction of the change, and carry
 * the version the change produced: the read model relies on that version to ignore old or repeated events (TM-01).
 * Also covers the snapshot used to (re)build a read model.
 */
@SpringBootTest
class CatalogEventsOutboxIntegrationTest {

    @Autowired
    private BookService bookService;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private BookCopyService copyService;
    @Autowired
    private CatalogSnapshotService snapshotService;
    @Autowired
    private CatalogSnapshotRequestConsumer snapshotRequests;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private FeatureReleaseRepository featureReleaseRepository;
    @Autowired
    private CatalogEventPublisher eventPublisher;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void eachChangeOfABookIsPublishedWithTheVersionItProduced() throws Exception {
        Author author = authorService.create(new CreateAuthorRequest("Autora Eventos", "Biografia", null, null));
        String isbn = TestData.randomIsbn13();
        Book created = bookService.create(createRequest(author), isbn);

        JsonNode createdEvent = single("BOOK_CREATED", isbn);
        assertThat(createdEvent.get("producer").asText()).isEqualTo("lms-books");
        // the envelope of the events catalogue (and of the CDC contract): ISO-8601 instant, not a timestamp
        assertThat(createdEvent.get("occurredAt").isTextual()).isTrue();
        assertThat(createdEvent.at("/payload/title").asText()).isEqualTo("Eventos e versões");
        assertThat(createdEvent.at("/payload/genre").asText()).isEqualTo(genre());
        assertThat(createdEvent.at("/payload/authors/0/name").asText()).isEqualTo("Autora Eventos");
        assertThat(createdEvent.at("/payload/authorIds/0").asLong()).isEqualTo(author.getAuthorNumber());
        assertThat(createdEvent.at("/payload/version").asLong()).isEqualTo(created.getVersion());

        UpdateBookRequest update = new UpdateBookRequest();
        update.setIsbn(isbn);
        update.setTitle("Título novo");
        Book updated = bookService.update(update, created.getVersion());

        JsonNode updatedEvent = single("BOOK_UPDATED", isbn);
        assertThat(updatedEvent.at("/payload/title").asText()).isEqualTo("Título novo");
        assertThat(updatedEvent.at("/payload/version").asLong()).isEqualTo(updated.getVersion())
                .isGreaterThan(createdEvent.at("/payload/version").asLong());
        assertThat(outbox("BOOK_UPDATED", isbn).get(0).getRoutingKey()).isEqualTo("books.book.updated");
        assertThat(outbox("BOOK_UPDATED", isbn).get(0).getStatus()).isEqualTo(OutboxStatus.PENDING);
    }

    @Test
    void anAuthorChangeIsPublishedWithItsNewVersion() throws Exception {
        Author author = authorService.create(new CreateAuthorRequest("Autor Antes", "Bio", null, null));
        String key = String.valueOf(author.getAuthorNumber());
        JsonNode createdEvent = single("AuthorCreated", key);
        assertThat(createdEvent.at("/payload/name").asText()).isEqualTo("Autor Antes");

        UpdateAuthorRequest update = new UpdateAuthorRequest();
        update.setName("Autor Depois");
        Author updated = authorService.partialUpdate(author.getAuthorNumber(), update, author.getVersion());

        JsonNode updatedEvent = single("AuthorUpdated", key);
        assertThat(updatedEvent.at("/payload/name").asText()).isEqualTo("Autor Depois");
        assertThat(updatedEvent.at("/payload/version").asLong()).isEqualTo(updated.getVersion())
                .isGreaterThan(createdEvent.at("/payload/version").asLong());
    }

    @Test
    void theSnapshotRepublishesTheWholeCatalogueThroughTheOutbox() throws Exception {
        Author author = authorService.create(new CreateAuthorRequest("Autora Snapshot", "Bio", null, null));
        String isbn = TestData.randomIsbn13();
        bookService.create(createRequest(author), isbn);
        String copyId = copyService.addCopy(isbn).getCopyId();

        CatalogSnapshotService.Snapshot snapshot = snapshotService.republishAll();

        assertThat(snapshot.authors()).isPositive();
        assertThat(snapshot.books()).isPositive();
        assertThat(snapshot.copies()).isPositive();
        assertThat(outbox("BOOK_UPDATED", isbn)).hasSize(1);

        // the same snapshot, asked for by a query replica with an empty read model
        assertThat(snapshotRequests.handle(TestData.event("CatalogSnapshotRequested", "lms-books-query", null,
                objectMapper.createObjectNode()))).isTrue();
        assertThat(snapshotRequests.handle(TestData.event("SomethingElse", "lms-books-query", null,
                objectMapper.createObjectNode()))).isFalse();
        assertThat(outbox("BOOK_UPDATED", isbn)).hasSize(2);
        assertThat(outbox("BookCopyStatusChanged", copyId)).hasSize(2);
        assertThat(outbox("AuthorUpdated", String.valueOf(author.getAuthorNumber()))).hasSize(2);
    }

    @Test
    void theSnapshotGoesThroughEveryPageOnce() throws Exception {
        Author author = authorService.create(new CreateAuthorRequest("Autora Páginas", "Bio", null, null));
        List<String> isbns = Stream.generate(TestData::randomIsbn13).limit(5).toList();
        for (String isbn : isbns) {
            bookService.create(createRequest(author), isbn);
        }

        CatalogSnapshotService.Snapshot snapshot = new CatalogSnapshotService(entityManager, featureReleaseRepository,
                eventPublisher, transactionManager, 2).republishAll();

        assertThat(snapshot.books()).isGreaterThanOrEqualTo(5);
        for (String isbn : isbns) {
            assertThat(outbox("BOOK_UPDATED", isbn)).hasSize(1);
        }
    }

    private CreateBookRequest createRequest(Author author) {
        CreateBookRequest request = new CreateBookRequest();
        request.setTitle("Eventos e versões");
        request.setDescription("Descrição");
        request.setGenre(genre());
        request.setAuthors(List.of(author.getAuthorNumber()));
        return request;
    }

    private String genre() {
        return genreRepository.findByString("Eventos")
                .orElseGet(() -> genreRepository.save(new Genre("Eventos"))).toString();
    }

    private JsonNode single(String eventType, String aggregateId) throws Exception {
        List<OutboxEvent> events = outbox(eventType, aggregateId);
        assertThat(events).as(eventType + " " + aggregateId).hasSize(1);
        return objectMapper.readTree(events.get(0).getPayload());
    }

    private List<OutboxEvent> outbox(String eventType, String aggregateId) {
        return outboxEventRepository.findByEventTypeOrderByCreatedAtAsc(eventType).stream()
                .filter(e -> e.getAggregateId().equals(aggregateId))
                .toList();
    }
}
