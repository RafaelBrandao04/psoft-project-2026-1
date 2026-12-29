package pt.psoft.g1.psoftg1.catalogquery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.CopyDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.FeatureReleaseDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelMarker;
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjectionConsumer;
import pt.psoft.g1.psoftg1.catalogquery.projection.ReadModelBootstrap;
import pt.psoft.g1.psoftg1.shared.events.AuthorEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookCopyEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookEventPayload;
import pt.psoft.g1.psoftg1.shared.events.FeatureReleaseEventPayload;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The query role of lms-books on a real MongoDB: it starts without PostgreSQL, applies the catalogue events in a way
 * that tolerates duplicates and reordering, and answers the read endpoints with the representations of the supplied
 * service. The events are delivered by calling the consumer, as the listener would (no RabbitMQ needed).
 */
@Testcontainers(disabledWithoutDocker = true)
// the periodic read model check is called by the tests, not by the scheduler
// and the release is read on every request, so a test sees the release the previous step projected
@SpringBootTest(properties = { "lms.read-model.check-interval=PT1H", "lms.features.cache-ttl=PT0S" })
@AutoConfigureMockMvc
@ActiveProfiles("query")
class CatalogQuerySideIT {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0.14");

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("books_query"));
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MongoTemplate mongo;
    @Autowired
    private CatalogProjectionConsumer consumer;
    @Autowired
    private ApplicationContext context;
    @MockBean
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ReadModelBootstrap readModelBootstrap;

    @BeforeEach
    void emptyReadModel() {
        mongo.dropCollection(BookDocument.class);
        mongo.dropCollection(AuthorDocument.class);
        mongo.dropCollection(CopyDocument.class);
        mongo.dropCollection(FeatureReleaseDocument.class);
        // the history of the lendings is covered by LibraryStatisticsIT
        mongo.save(new ReadModelMarker(ReadModelMarker.LENDING_HISTORY, Instant.now()));
    }

    @Test
    void theQueryRoleRunsWithoutTheCommandSide() {
        assertThat(context.getBeanNamesForType(DataSource.class)).isEmpty();
        assertThat(context.containsBean("bookServiceImpl")).isFalse();
        assertThat(context.containsBean("outboxRelay")).isFalse();
        assertThat(context.containsBean("bookQueryController")).isTrue();
    }

    @Test
    void aReplicaThatStartsWithAnEmptyReadModelAsksForASnapshot() {
        readModelBootstrap.requestSnapshotIfEmpty();
        ArgumentCaptor<Message> request = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq("lms.events"), eq("books.catalog.snapshot.requested"), request.capture());
        assertThat(new String(request.getValue().getBody(), StandardCharsets.UTF_8))
                .contains("\"eventType\":\"CatalogSnapshotRequested\"", "\"producer\":\"lms-books-query\"");

        apply("AuthorCreated", author(1L, "Ana Pereira", 0L));
        readModelBootstrap.requestSnapshotIfEmpty();
        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void afterAReadModelFailureTheIndexesAreCreatedAgainAndASnapshotIsRequested() {
        apply("BOOK_CREATED", book("9789720049576", "Maias", "Romance", 0L));
        assertThat(indexNames(BookDocument.class)).containsExactly("_id_");

        readModelBootstrap.markFailure();
        readModelBootstrap.checkReadModel();

        ArgumentCaptor<Message> request = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq("lms.events"), eq("books.catalog.snapshot.requested"), request.capture());
        assertThat(new String(request.getValue().getBody(), StandardCharsets.UTF_8))
                .contains("\"reason\":\"READ_MODEL_RECOVERED\"");
        assertThat(indexNames(BookDocument.class)).contains("title_1", "genre_1", "authors.name_1");
    }

    @Test
    void olderAndRepeatedEventsDoNotOverwriteNewerState() {
        assertThat(apply("BOOK_UPDATED", book("9782826012092", "Versão 2", "Infantil", 2L))).isTrue();
        assertThat(apply("BOOK_CREATED", book("9782826012092", "Versão 0", "Infantil", 0L))).as("late").isFalse();
        assertThat(apply("BOOK_UPDATED", book("9782826012092", "Versão 2", "Infantil", 2L))).as("repeated")
                .isFalse();
        assertThat(mongo.findById("9782826012092", BookDocument.class).getTitle()).isEqualTo("Versão 2");

        assertThat(apply("BOOK_UPDATED", book("9782826012092", "Versão 3", "Infantil", 3L))).isTrue();
        assertThat(mongo.findById("9782826012092", BookDocument.class).getTitle()).isEqualTo("Versão 3");
    }

    @Test
    void anAuthorRenameReachesTheBooksAndIsNotUndoneByAnOlderBookEvent() {
        apply("AuthorCreated", author(1L, "Nome Antigo", 0L));
        apply("BOOK_CREATED", book("9782826012092", "Livro", "Infantil", 0L));
        apply("AuthorUpdated", author(1L, "Nome Novo", 1L));
        assertThat(mongo.findById("9782826012092", BookDocument.class).getAuthors())
                .extracting(BookDocument.AuthorRef::getName).containsExactly("Nome Novo");

        // a book event built before the rename still carries the old name: the read model keeps the new one
        apply("BOOK_UPDATED", book("9782826012092", "Livro revisto", "Infantil", 1L));
        assertThat(mongo.findById("9782826012092", BookDocument.class).getAuthors())
                .extracting(BookDocument.AuthorRef::getName).containsExactly("Nome Novo");
    }

    @Test
    void copyEventsFollowTheVersionAndARefusedLossChangesNothing() {
        apply("BookCopyAdded", copy("COPY-9782826012092-01", "AVAILABLE", 0L));
        apply("BookCopyMarkedLost", copy("COPY-9782826012092-01", "LOST", 2L));
        apply("BookCopyStatusChanged", copy("COPY-9782826012092-01", "LENT", 1L));
        assertThat(mongo.findById("COPY-9782826012092-01", CopyDocument.class).getStatus()).isEqualTo("LOST");
        assertThat(apply("BookCopyMarkLostFailed", new BookCopyEventPayload(UUID.randomUUID(), "9782826012092",
                "COPY-9782826012092-01", null, null, null, false, "COPY_ALREADY_LOST", null))).isFalse();
        assertThat(apply("GenreConsolidated", objectMapper.createObjectNode())).isFalse();
    }

    @Test
    void booksAreReadWithTheRepresentationAndETagOfTheSuppliedService() throws Exception {
        catalogue();
        mockMvc.perform(get("/api/books/9782826012092").with(reader()))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"4\""))
                .andExpect(jsonPath("$.isbn").value("9782826012092"))
                .andExpect(jsonPath("$.title").value("O Inspetor Max"))
                .andExpect(jsonPath("$.genre").value("Infantil"))
                .andExpect(jsonPath("$.authors", contains("Ana Pereira", "Rui Costa")))
                .andExpect(jsonPath("$._links.self", endsWith("/api/books/9782826012092")))
                .andExpect(jsonPath("$._links.authors[0].href", endsWith("/api/authors/1")))
                .andExpect(jsonPath("$._links.photo", endsWith("/api/books/9782826012092/photo")));
        mockMvc.perform(get("/api/books/9780000000000").with(reader())).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/9782826012092")).andExpect(status().isUnauthorized());
    }

    @Test
    void findBooksIsAnOrOfTitleGenreAndAuthorPrefixSortedByTitle() throws Exception {
        catalogue();
        mockMvc.perform(get("/api/books").param("title", "Max").param("genre", "Romance").with(reader()))
                .andExpect(jsonPath("$.items[*].title", contains("Amor de Perdição", "Maias", "O Inspetor Max")));
        mockMvc.perform(get("/api/books").param("authorName", "Rui").with(reader()))
                .andExpect(jsonPath("$.items[*].isbn", contains("9789720046711", "9782826012092")));
        mockMvc.perform(get("/api/books").param("authorName", "ui").with(reader()))
                .andExpect(status().isNotFound());
        // the text is a literal, not a pattern
        mockMvc.perform(get("/api/books").param("title", ".*").with(reader())).andExpect(status().isNotFound());
    }

    @Test
    void searchIsAnAndOfPrefixesPaginatedFromPageOne() throws Exception {
        catalogue();
        search("{\"page\":{\"number\":1,\"limit\":1},\"query\":{\"genre\":\"\"}}")
                .andExpect(jsonPath("$.items[*].title", contains("Amor de Perdição")));
        search("{\"page\":{\"number\":2,\"limit\":1},\"query\":{}}")
                .andExpect(jsonPath("$.items[*].title", contains("Maias")));
        search("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"genre\":\"Inf\",\"authorName\":\"Ana\"}}")
                .andExpect(jsonPath("$.items[*].isbn", contains("9782826012092")));
        search("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"title\":\"Inspetor\"}}")
                .andExpect(jsonPath("$.items", hasSize(0)));
        search("{\"page\":{\"number\":0,\"limit\":10},\"query\":{}}").andExpect(status().isBadRequest());
    }

    @Test
    void authorsTheirBooksAndCoAuthorsAreReadFromTheReadModel() throws Exception {
        catalogue();
        mockMvc.perform(get("/api/authors/1").with(reader()))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.name").value("Ana Pereira"))
                .andExpect(jsonPath("$.photo").doesNotExist())
                .andExpect(jsonPath("$._links.booksByAuthor", endsWith("/api/authors/1/books")));
        mockMvc.perform(get("/api/authors").param("name", "An").with(reader()))
                .andExpect(jsonPath("$.items[*].authorNumber", contains(1)));
        mockMvc.perform(get("/api/authors/1/books").with(reader()))
                .andExpect(jsonPath("$.items[*].title", contains("Maias", "O Inspetor Max")));
        mockMvc.perform(get("/api/authors/1/coauthors").with(reader()))
                .andExpect(jsonPath("$.author.name").value("Ana Pereira"))
                .andExpect(jsonPath("$.coauthors[*].name", contains("Rui Costa")))
                .andExpect(jsonPath("$.coauthors[0].books[*].isbn", contains("9789720046711", "9782826012092")));
        mockMvc.perform(get("/api/authors/99/books").with(reader())).andExpect(status().isNotFound());
    }

    @Test
    void copiesAreReadPerBook() throws Exception {
        catalogue();
        apply("BookCopyAdded", copy("COPY-9782826012092-01", "AVAILABLE", 0L));
        apply("BookCopyAdded", copy("COPY-9782826012092-02", "AVAILABLE", 0L));
        mockMvc.perform(get("/api/books/9782826012092/copies").with(librarian()))
                .andExpect(jsonPath("$.items[*].copyId", contains("COPY-9782826012092-01", "COPY-9782826012092-02")));
        mockMvc.perform(get("/api/books/9782826012092/copies/COPY-9782826012092-02").with(librarian()))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
        mockMvc.perform(get("/api/books/9789999999999/copies/COPY-9782826012092-02").with(librarian()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/9782826012092/copies").with(reader())).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheAudienceOfTheProjectedStageSeesTheRelatedBooks() throws Exception {
        catalogue();
        // never released: hidden from everyone, even the internal users
        related("9789720049576", user("maria@gmail.com")).andExpect(status().isNotFound());

        assertThat(apply("FeatureReleaseChanged", release("INTERNAL", 0L))).isTrue();
        related("9789720049576", user("Maria@gmail.com")).andExpect(status().isOk());
        related("9789720049576", user("joao@gmail.com")).andExpect(status().isNotFound());
        related("9789720049576", user("pedro@gmail.com")).andExpect(status().isNotFound());

        assertThat(apply("FeatureReleaseChanged", release("BETA", 1L))).isTrue();
        related("9789720049576", user("maria@gmail.com")).andExpect(status().isOk());
        related("9789720049576", user("joao@gmail.com")).andExpect(status().isOk());
        related("9789720049576", user("pedro@gmail.com")).andExpect(status().isNotFound());

        // a late or repeated event does not take the release back
        assertThat(apply("FeatureReleaseChanged", release("INTERNAL", 0L))).isFalse();
        related("9789720049576", user("joao@gmail.com")).andExpect(status().isOk());

        assertThat(apply("FeatureReleaseChanged", release("GENERAL", 2L))).isTrue();
        related("9789720049576", user("pedro@gmail.com")).andExpect(status().isOk());

        // the kill switch: back to OFF, hidden from everyone at once
        assertThat(apply("FeatureReleaseChanged", release("OFF", 3L))).isTrue();
        related("9789720049576", user("maria@gmail.com")).andExpect(status().isNotFound());
        related("9789720049576", user("pedro@gmail.com")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/9789720049576/related")).andExpect(status().isUnauthorized());
    }

    @Test
    void theAppliedReleaseIsReadByLibrariansOnly() throws Exception {
        mockMvc.perform(get("/api/admin/features/related-books").with(librarian()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("OFF"))
                .andExpect(jsonPath("$.version").doesNotExist());
        apply("FeatureReleaseChanged", release("BETA", 5L));
        mockMvc.perform(get("/api/admin/features/related-books").with(librarian()))
                .andExpect(header().string("ETag", "\"5\""))
                .andExpect(jsonPath("$.stage").value("BETA"))
                .andExpect(jsonPath("$.internalUsers", contains("maria@gmail.com")))
                .andExpect(jsonPath("$.betaUsers", contains("joao@gmail.com")))
                .andExpect(jsonPath("$.reason").value("stage BETA"));
        mockMvc.perform(get("/api/admin/features/related-books").with(reader())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/features/unknown").with(librarian())).andExpect(status().isNotFound());
    }

    @Test
    void relatedBooksAreRankedByCommonAuthorsThenGenreThenTitle() throws Exception {
        catalogue();
        apply("FeatureReleaseChanged", release("GENERAL", 0L));

        // Maias (Ana Pereira, Romance): the book of the same author before the one of the same genre
        related("9789720049576", reader())
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store, private"))
                .andExpect(header().stringValues("Vary", hasItem("Authorization")))
                .andExpect(jsonPath("$.items[*].book.isbn", contains("9782826012092", "9789720046711")))
                .andExpect(jsonPath("$.items[*].score", contains(2, 1)))
                .andExpect(jsonPath("$.items[0].reasons", contains("same author: Ana Pereira")))
                .andExpect(jsonPath("$.items[1].reasons", contains("same genre: Romance")))
                .andExpect(jsonPath("$.items[0].book._links.self", endsWith("/api/books/9782826012092")));
        // O Inspetor Max (Ana Pereira and Rui Costa): same score, by title
        related("9782826012092", reader())
                .andExpect(jsonPath("$.items[*].book.title", contains("Amor de Perdição", "Maias")));
        mockMvc.perform(get("/api/books/9782826012092/related").param("limit", "1").with(reader()))
                .andExpect(jsonPath("$.items[*].book.title", contains("Amor de Perdição")));
        mockMvc.perform(get("/api/books/9782826012092/related").param("limit", "0").with(reader()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/books/9782826012092/related").param("limit", "21").with(reader()))
                .andExpect(status().isBadRequest());
        related("9780000000000", reader()).andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.ResultActions related(String isbn, RequestPostProcessor user)
            throws Exception {
        return mockMvc.perform(get("/api/books/" + isbn + "/related").with(user));
    }

    private static FeatureReleaseEventPayload release(String stage, long version) {
        return new FeatureReleaseEventPayload("related-books", stage, List.of("maria@gmail.com"),
                List.of("joao@gmail.com"), "maria@gmail.com", Instant.now(), "stage " + stage, version);
    }

    private static RequestPostProcessor user(String username) {
        return jwt().jwt(j -> j.subject("9," + username)).authorities(new SimpleGrantedAuthority("ROLE_READER"));
    }

    private void catalogue() {
        apply("AuthorCreated", author(1L, "Ana Pereira", 0L));
        apply("AuthorCreated", author(2L, "Rui Costa", 0L));
        apply("BOOK_UPDATED", new BookEventPayload("9782826012092", "O Inspetor Max", "Cão detetive", "Infantil",
                List.of(1L, 2L), List.of(new BookEventPayload.AuthorRef(1L, "Ana Pereira"),
                        new BookEventPayload.AuthorRef(2L, "Rui Costa")), null, 4L));
        apply("BOOK_CREATED", book("9789720049576", "Maias", "Romance", 0L));
        apply("BOOK_CREATED", new BookEventPayload("9789720046711", "Amor de Perdição", null, "Romance",
                List.of(2L), List.of(new BookEventPayload.AuthorRef(2L, "Rui Costa")), null, 0L));
    }

    private org.springframework.test.web.servlet.ResultActions search(String body) throws Exception {
        return mockMvc.perform(post("/api/books/search").with(reader()).contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private List<String> indexNames(Class<?> type) {
        return mongo.indexOps(type).getIndexInfo().stream().map(IndexInfo::getName).toList();
    }

    private boolean apply(String type, Object payload) {
        JsonNode node = objectMapper.valueToTree(payload);
        return consumer.handle(DomainEventEnvelope.<JsonNode>builder().eventId(UUID.randomUUID()).eventType(type)
                .eventVersion(1).occurredAt(Instant.now()).producer("lms-books").payload(node).build());
    }

    private static BookEventPayload book(String isbn, String title, String genre, long version) {
        return new BookEventPayload(isbn, title, null, genre, List.of(1L),
                List.of(new BookEventPayload.AuthorRef(1L, "Ana Pereira")), null, version);
    }

    private static AuthorEventPayload author(long number, String name, long version) {
        return new AuthorEventPayload(number, name, "Bio", null, version);
    }

    private static BookCopyEventPayload copy(String copyId, String status, long version) {
        return new BookCopyEventPayload(null, "9782826012092", copyId, status, version, null, null, null, null);
    }

    private static RequestPostProcessor reader() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_READER"));
    }

    private static RequestPostProcessor librarian() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"));
    }
}
