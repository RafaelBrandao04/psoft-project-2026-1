package pt.psoft.g1.psoftg1.genremanagement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.repositories.AuthorRepository;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.genremanagement.infrastructure.messaging.GenreConsolidationEventsConsumer;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;

/**
 * Opaque-box tests of the RF1 Saga in lms-books: REST Process API + service + repositories + Outbox + consumer,
 * on H2 and without RabbitMQ. The lms-readers replies are delivered by calling the consumer, as the listener would.
 * Each test creates its own genres and books; the context is discarded at the end because genres are deleted.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class GenreConsolidationSagaIntegrationTest {

    private static final String API = "/api/genres/consolidations";
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private AuthorRepository authorRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private GenreConsolidationService consolidationService;
    @Autowired
    private GenreConsolidationEventsConsumer consumer;
    @Value("${lms.sagas.genre-consolidation.timeout}")
    private Duration timeout;

    @Test
    void requestIsAcceptedAndPublishedThroughTheOutboxWhileTheCatalogueStaysUnchanged() throws Exception {
        Fixture f = fixture(2);

        BodyActions response = startConsolidation(f.source(), f.target())
                .andExpect(status().isAccepted())
                .andExpect(header().string("Retry-After", "2"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.sourceGenre").value(f.source()))
                .andExpect(jsonPath("$.targetGenre").value(f.target()));
        UUID sagaId = UUID.fromString(response.andReturnBody().get("sagaId").asText());
        assertTrue(response.header("Location").endsWith(API + "/" + sagaId));

        List<OutboxEvent> requested = outbox(sagaId, "GenreConsolidationRequested");
        assertEquals(1, requested.size());
        assertEquals("books.genre.consolidation.requested", requested.get(0).getRoutingKey());
        JsonNode envelope = objectMapper.readTree(requested.get(0).getPayload());
        assertEquals("lms-books", envelope.get("producer").asText());
        assertEquals(sagaId.toString(), envelope.get("correlationId").asText());
        assertEquals(sagaId.toString(), envelope.at("/payload/sagaId").asText());
        assertEquals(f.source(), envelope.at("/payload/sourceGenre").asText());
        assertEquals(f.target(), envelope.at("/payload/targetGenre").asText());

        // PENDING is invisible to the catalogue: nothing moves until lms-readers confirms
        assertBooksIn(f.isbns(), f.source());
        assertTrue(genreRepository.findByString(f.source()).isPresent());

        librarian(get(API + "/" + sagaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void readersConfirmationReclassifiesTheBooksAndRemovesTheRedundantGenre() throws Exception {
        Fixture f = fixture(2);
        UUID sagaId = start(f);

        assertTrue(consumer.handle(readersReply("GenreConsolidationReadersUpdated", sagaId, f, 7, null)));

        librarian(get(API + "/" + sagaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.booksReclassified").value(2))
                .andExpect(jsonPath("$.readersUpdated").value(7));
        assertBooksIn(f.isbns(), f.target());
        assertFalse(genreRepository.findByString(f.source()).isPresent());
        assertTrue(genreRepository.findByString(f.target()).isPresent());

        List<OutboxEvent> consolidated = outbox(sagaId, "GenreConsolidated");
        assertEquals(1, consolidated.size());
        assertEquals(2, objectMapper.readTree(consolidated.get(0).getPayload()).at("/payload/booksReclassified")
                .asInt());
        assertTrue(outbox(sagaId, "GenreConsolidationCancelled").isEmpty());
    }

    @Test
    void readersFailureFailsTheSagaAndLeavesTheCatalogueAsItWas() throws Exception {
        Fixture f = fixture(1);
        UUID sagaId = start(f);

        consumer.handle(readersReply("GenreConsolidationReadersFailed", sagaId, f, 0,
                "sourceGenre and targetGenre must not be blank"));

        librarian(get(API + "/" + sagaId))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureReason").value("sourceGenre and targetGenre must not be blank"));
        assertBooksIn(f.isbns(), f.source());
        assertTrue(genreRepository.findByString(f.source()).isPresent());
        // lms-readers already rolled back its step: no compensation is sent
        assertTrue(outbox(sagaId, "GenreConsolidationCancelled").isEmpty());
    }

    @Test
    void timeoutCancelsTheSagaAndALateConfirmationIsCompensatedAgain() throws Exception {
        Fixture f = fixture(1);
        UUID sagaId = start(f);

        // Before the deadline nothing is cancelled
        consolidationService.cancelOverdue(Instant.now());
        librarian(get(API + "/" + sagaId)).andExpect(jsonPath("$.status").value("PENDING"));

        int cancelled = consolidationService.cancelOverdue(Instant.now().plus(timeout).plusSeconds(1));
        assertTrue(cancelled >= 1);
        librarian(get(API + "/" + sagaId))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.failureReason").value("SAGA_TIMEOUT"));
        List<OutboxEvent> compensation = outbox(sagaId, "GenreConsolidationCancelled");
        assertEquals(1, compensation.size());
        assertEquals("books.genre.consolidation.cancelled", compensation.get(0).getRoutingKey());
        assertEquals("SAGA_TIMEOUT",
                objectMapper.readTree(compensation.get(0).getPayload()).at("/payload/reason").asText());

        // lms-readers answers after lms-books gave up: the catalogue stays and the compensation is sent again
        consumer.handle(readersReply("GenreConsolidationReadersUpdated", sagaId, f, 3, null));
        librarian(get(API + "/" + sagaId)).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(2, outbox(sagaId, "GenreConsolidationCancelled").size());
        assertBooksIn(f.isbns(), f.source());
        assertTrue(genreRepository.findByString(f.source()).isPresent());
    }

    @Test
    void aRedeliveredReplyHasNoSecondEffect() throws Exception {
        Fixture f = fixture(1);
        UUID sagaId = start(f);
        DomainEventEnvelope<JsonNode> reply = readersReply("GenreConsolidationReadersUpdated", sagaId, f, 1, null);

        assertTrue(consumer.handle(reply));
        assertFalse(consumer.handle(reply));

        assertEquals(1, outbox(sagaId, "GenreConsolidated").size());
        librarian(get(API + "/" + sagaId)).andExpect(jsonPath("$.booksReclassified").value(1));
    }

    @Test
    void invalidRequestsAreRejectedBeforeAnySagaStarts() throws Exception {
        Fixture f = fixture(0);
        String third = newGenre("Terceiro");

        startConsolidation(f.source(), f.source()).andExpect(status().isBadRequest());
        startConsolidation(" ", f.target()).andExpect(status().isBadRequest());
        startConsolidation("Género Inexistente " + UUID.randomUUID(), f.target()).andExpect(status().isNotFound());

        UUID sagaId = start(f);
        // Any request that touches a genre of a PENDING Saga is refused, as source or as target
        startConsolidation(f.source(), f.target()).andExpect(status().isConflict());
        startConsolidation(f.target(), third).andExpect(status().isConflict());
        startConsolidation(third, f.source()).andExpect(status().isConflict());

        // Once the Saga finishes, the target genre can be used again
        consumer.handle(readersReply("GenreConsolidationReadersUpdated", sagaId, f, 0, null));
        startConsolidation(f.target(), third).andExpect(status().isAccepted());
    }

    @Test
    void onlyLibrariansCanUseTheProcessApi() throws Exception {
        Fixture f = fixture(0);
        String body = requestBody(f.source(), f.target());

        mockMvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(body)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_READER"))))
                .andExpect(status().isForbidden());
        librarian(get(API + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------------------------------------------------

    private record Fixture(String source, String target, List<String> isbns) {
    }

    private Fixture fixture(int booksInSource) {
        String source = newGenre("Fonte");
        String target = newGenre("Destino");
        Genre sourceGenre = genreRepository.findByString(source).orElseThrow();
        Author author = authorRepository.save(new Author("Autora Saga", "Biografia de teste", null));
        List<String> isbns = new ArrayList<>();
        for (int i = 0; i < booksInSource; i++) {
            String isbn = randomIsbn13();
            bookRepository.save(new Book(isbn, "Livro " + i, null, sourceGenre, List.of(author), null));
            isbns.add(isbn);
        }
        return new Fixture(source, target, isbns);
    }

    private String newGenre(String prefix) {
        String name = prefix + " " + SEQUENCE.incrementAndGet() + " " + UUID.randomUUID().toString().substring(0, 8);
        genreRepository.save(new Genre(name));
        return name;
    }

    private UUID start(Fixture f) throws Exception {
        JsonNode body = startConsolidation(f.source(), f.target()).andExpect(status().isAccepted()).andReturnBody();
        return UUID.fromString(body.get("sagaId").asText());
    }

    private BodyActions startConsolidation(String source, String target) throws Exception {
        return new BodyActions(librarian(post(API).contentType(MediaType.APPLICATION_JSON)
                .content(requestBody(source, target))));
    }

    private ResultActions librarian(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))));
    }

    private String requestBody(String source, String target) throws Exception {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("sourceGenre", source);
        node.put("targetGenre", target);
        return objectMapper.writeValueAsString(node);
    }

    private DomainEventEnvelope<JsonNode> readersReply(String type, UUID sagaId, Fixture f, int readers,
            String errorReason) {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("sagaId", sagaId.toString());
        payload.put("sourceGenre", f.source());
        payload.put("targetGenre", f.target());
        payload.put("updatedReadersCount", readers);
        if (errorReason == null) {
            payload.putNull("errorReason");
        } else {
            payload.put("errorReason", errorReason);
        }
        return DomainEventEnvelope.<JsonNode>builder()
                .eventId(UUID.randomUUID())
                .eventType(type)
                .eventVersion(1)
                .occurredAt(Instant.now())
                .producer("lms-readers")
                .correlationId(sagaId)
                .payload(payload)
                .build();
    }

    private List<OutboxEvent> outbox(UUID sagaId, String eventType) {
        return outboxEventRepository.findByEventTypeOrderByCreatedAtAsc(eventType).stream()
                .filter(e -> e.getAggregateId().equals(sagaId.toString()))
                .toList();
    }

    private void assertBooksIn(List<String> isbns, String genre) {
        for (String isbn : isbns) {
            assertEquals(genre, bookRepository.findByIsbn(isbn).orElseThrow().getGenre().getGenre());
        }
    }

    private static String randomIsbn13() {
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

    /** Small helper to keep MockMvc assertions fluent and read the JSON body at the end. */
    private final class BodyActions {
        private final ResultActions actions;

        private BodyActions(ResultActions actions) {
            this.actions = actions;
        }

        BodyActions andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            actions.andExpect(matcher);
            return this;
        }

        JsonNode andReturnBody() throws Exception {
            return objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
        }

        String header(String name) {
            String value = actions.andReturn().getResponse().getHeader(name);
            return value == null ? "" : value;
        }
    }
}
