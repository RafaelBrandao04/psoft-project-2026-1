package pt.psoft.g1.psoftg1.inventorymanagement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import pt.psoft.g1.psoftg1.TestData;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.repositories.AuthorRepository;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.infrastructure.messaging.BookInventoryEventsConsumer;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopyStatus;
import pt.psoft.g1.psoftg1.inventorymanagement.model.EarlyReturn;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.BookCopyRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.EarlyReturnRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.services.BookCopyService;
import pt.psoft.g1.psoftg1.inventorymanagement.services.EarlyReturnHousekeeping;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Opaque-box tests of the book copies in lms-books: REST, service, repositories, Outbox and the consumer of the
 * lms-lendings events (RF3 step and lending facts), on H2 and without RabbitMQ. The events of lms-lendings are
 * delivered by calling the consumer, as the listener would.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookCopyInventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private AuthorRepository authorRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private BookCopyRepository copyRepository;
    @Autowired
    private BookCopyService copyService;
    @Autowired
    private BookInventoryEventsConsumer consumer;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private EarlyReturnRepository earlyReturns;
    @Autowired
    private EarlyReturnHousekeeping housekeeping;

    @Test
    void aLibrarianRegistersCopiesWithSequentialIdsAndEachOneIsPublished() throws Exception {
        String isbn = newBook();
        mockMvc.perform(post("/api/books/{isbn}/copies", isbn).with(librarian()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith(
                        "/api/books/" + isbn + "/copies/COPY-" + isbn + "-01")))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.copyId").value("COPY-" + isbn + "-01"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
        mockMvc.perform(post("/api/books/{isbn}/copies", isbn).with(librarian()))
                .andExpect(jsonPath("$.copyId").value("COPY-" + isbn + "-02"));

        List<JsonNode> added = events("BookCopyAdded", "COPY-" + isbn + "-");
        assertThat(added).hasSize(2);
        assertThat(added.get(0).at("/payload/isbn").asText()).isEqualTo(isbn);
        assertThat(added.get(0).at("/payload/status").asText()).isEqualTo("AVAILABLE");
        assertThat(added.get(0).at("/payload/version").isNumber()).isTrue();
    }

    @Test
    void onlyLibrariansRegisterCopiesAndOnlyOfExistingBooks() throws Exception {
        mockMvc.perform(post("/api/books/{isbn}/copies", newBook())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_READER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/books/{isbn}/copies", TestData.randomIsbn13()).with(librarian()))
                .andExpect(status().isNotFound());
    }

    @Test
    void lossReportedMarksTheLentCopyAsLostAndRepliesOnce() {
        BookCopy copy = copyService.addCopy(newBook());
        assertThat(consumer.handle(lendingEvent("LendingCreated", copy.getCopyId(), "2026/1"))).isTrue();
        UUID sagaId = UUID.randomUUID();
        DomainEventEnvelope<JsonNode> report = lossEvent("BookCopyLossReported", sagaId, copy, "2026/1");

        assertThat(consumer.handle(report)).isTrue();
        assertThat(consumer.handle(report)).as("redelivery").isFalse();

        BookCopy lost = copyRepository.findByCopyId(copy.getCopyId()).orElseThrow();
        assertThat(lost.getStatus()).isEqualTo(BookCopyStatus.LOST);
        assertThat(lost.getLendingNumber()).isEqualTo("2026/1");
        List<JsonNode> replies = events("BookCopyMarkedLost", copy.getCopyId());
        assertThat(replies).hasSize(1);
        JsonNode reply = replies.get(0);
        assertThat(reply.get("correlationId").asText()).isEqualTo(sagaId.toString());
        assertThat(reply.at("/payload/sagaId").asText()).isEqualTo(sagaId.toString());
        assertThat(reply.at("/payload/markedLost").asBoolean()).isTrue();
        assertThat(reply.at("/payload/status").asText()).isEqualTo("LOST");
        assertThat(routingKeyOf("BookCopyMarkedLost", copy.getCopyId())).isEqualTo("books.bookcopy.marked.lost");
    }

    @Test
    void anUnknownCopyOrACopyLostByAnotherSagaIsAnsweredWithFailure() {
        BookCopy unknown = new BookCopy(TestData.randomIsbn13(), 1);
        UUID sagaId = UUID.randomUUID();
        assertThat(consumer.handle(lossEvent("BookCopyLossReported", sagaId, unknown, null))).isTrue();
        JsonNode notFound = events("BookCopyMarkLostFailed", unknown.getCopyId()).get(0);
        assertThat(notFound.at("/payload/markedLost").asBoolean()).isFalse();
        assertThat(notFound.at("/payload/errorReason").asText()).isEqualTo("COPY_NOT_FOUND");
        assertThat(notFound.at("/payload/sagaId").asText()).isEqualTo(sagaId.toString());

        BookCopy copy = copyService.addCopy(newBook());
        UUID firstSaga = UUID.randomUUID();
        consumer.handle(lossEvent("BookCopyLossReported", firstSaga, copy, null));
        consumer.handle(lossEvent("BookCopyLossReported", UUID.randomUUID(), copy, null));
        JsonNode conflict = events("BookCopyMarkLostFailed", copy.getCopyId()).get(0);
        assertThat(conflict.at("/payload/errorReason").asText()).isEqualTo("COPY_ALREADY_LOST");
        BookCopy stillLost = copyRepository.findByCopyId(copy.getCopyId()).orElseThrow();
        assertThat(stillLost.getStatus()).isEqualTo(BookCopyStatus.LOST);
        assertThat(stillLost.getLossSagaId()).isEqualTo(firstSaga);
    }

    @Test
    void theCompensationRevertsTheLossOnlyForTheSagaThatMadeIt() {
        BookCopy copy = copyService.addCopy(newBook());
        consumer.handle(lendingEvent("LendingCreated", copy.getCopyId(), "2026/7"));
        UUID sagaId = UUID.randomUUID();
        consumer.handle(lossEvent("BookCopyLossReported", sagaId, copy, "2026/7"));

        consumer.handle(lossEvent("BookCopyLossCancelled", UUID.randomUUID(), copy, null));
        assertThat(copyRepository.findByCopyId(copy.getCopyId()).orElseThrow().getStatus())
                .isEqualTo(BookCopyStatus.LOST);

        assertThat(consumer.handle(lossEvent("BookCopyLossCancelled", sagaId, copy, null))).isTrue();
        assertThat(copyRepository.findByCopyId(copy.getCopyId()).orElseThrow().getStatus())
                .isEqualTo(BookCopyStatus.LENT);
        JsonNode changed = events("BookCopyStatusChanged", copy.getCopyId()).stream()
                .filter(e -> "LOSS_CANCELLED".equals(e.at("/payload/reason").asText())).findFirst().orElseThrow();
        assertThat(changed.at("/payload/status").asText()).isEqualTo("LENT");
        // a compensation for a copy this service does not know has nothing to undo
        assertThat(consumer.handle(lossEvent("BookCopyLossCancelled", sagaId,
                new BookCopy(TestData.randomIsbn13(), 1), null))).isTrue();
    }

    @Test
    void lendingFactsMoveTheCopyAndEventsWithoutCopyAreIgnored() {
        BookCopy copy = copyService.addCopy(newBook());
        assertThat(consumer.handle(lendingEvent("LendingCreated", copy.getCopyId(), "2026/3"))).isTrue();
        assertThat(copyRepository.findByCopyId(copy.getCopyId()).orElseThrow().getStatus())
                .isEqualTo(BookCopyStatus.LENT);
        assertThat(consumer.handle(lendingEvent("LendingReturned", copy.getCopyId(), "2026/3"))).isTrue();
        assertThat(copyRepository.findByCopyId(copy.getCopyId()).orElseThrow().getStatus())
                .isEqualTo(BookCopyStatus.AVAILABLE);
        assertThat(events("BookCopyStatusChanged", copy.getCopyId())).extracting(e -> e.at("/payload/reason").asText())
                .containsExactly("LENT", "RETURNED");

        assertThat(consumer.handle(lendingEvent("LendingCreated", "", "2026/5"))).isFalse();
        assertThat(consumer.handle(lendingEvent("LendingCreated", "COPY-UNKNOWN-01", "2026/6"))).isTrue();
        assertThat(consumer.handle(lendingEvent("ReaderCreated", copy.getCopyId(), null))).isFalse();
    }

    /**
     * lms-lendings lends the same copy twice in a row; the events arrive in every possible order. The copy must end as
     * lms-lendings has it: available after both returns, or lent in the second lending when it was not returned.
     */
    @Test
    void theFinalStateDoesNotDependOnTheOrderOfTheLendingEvents() {
        for (boolean secondReturned : new boolean[] { true, false }) {
            List<Integer> all = secondReturned ? List.of(0, 1, 2, 3) : List.of(0, 1, 2);
            for (List<Integer> order : permutations(all)) {
                BookCopy copy = copyService.addCopy(newBook());
                String first = "A" + UUID.randomUUID().toString().substring(0, 20);
                String second = "B" + first.substring(1);
                List<DomainEventEnvelope<JsonNode>> events = List.of(
                        lendingEvent("LendingCreated", copy.getCopyId(), first),
                        lendingEvent("LendingReturned", copy.getCopyId(), first),
                        lendingEvent("LendingCreated", copy.getCopyId(), second),
                        lendingEvent("LendingReturned", copy.getCopyId(), second));
                Instant start = Instant.parse("2026-12-30T10:00:00Z");
                for (int i = 0; i < events.size(); i++) {
                    events.get(i).setOccurredAt(start.plusMillis(i));
                }

                order.forEach(i -> consumer.handle(events.get(i)));

                BookCopy result = copyRepository.findByCopyId(copy.getCopyId()).orElseThrow();
                assertThat(result.getStatus()).as("order %s", order)
                        .isEqualTo(secondReturned ? BookCopyStatus.AVAILABLE : BookCopyStatus.LENT);
                assertThat(result.getLendingNumber()).as("order %s", order)
                        .isEqualTo(secondReturned ? null : second);
            }
        }
    }

    @Test
    void earlyReturnsAreDeletedAfterTheRetention() {
        earlyReturns.save(new EarlyReturn("2026/OLD", "COPY-X-01", Instant.now().minus(Duration.ofDays(31))));
        earlyReturns.save(new EarlyReturn("2026/NEW", "COPY-X-01", Instant.now().minus(Duration.ofDays(29))));

        housekeeping.purge();

        assertThat(earlyReturns.existsById("2026/OLD")).isFalse();
        assertThat(earlyReturns.existsById("2026/NEW")).isTrue();
    }

    private static List<List<Integer>> permutations(List<Integer> items) {
        if (items.isEmpty()) {
            return List.of(List.of());
        }
        List<List<Integer>> result = new ArrayList<>();
        for (Integer item : items) {
            List<Integer> rest = new ArrayList<>(items);
            rest.remove(item);
            for (List<Integer> tail : permutations(rest)) {
                List<Integer> order = new ArrayList<>(List.of(item));
                order.addAll(tail);
                result.add(order);
            }
        }
        return result;
    }

    @Test
    void aRequestWithoutCopyIdIsMalformed() {
        ObjectNode payload = objectMapper.createObjectNode().put("sagaId", UUID.randomUUID().toString());
        assertThatThrownBy(() -> consumer.handle(TestData.event("BookCopyLossReported", "lms-lendings", null,
                payload))).isInstanceOf(IllegalArgumentException.class);
    }

    private String newBook() {
        Genre genre = genreRepository.findByString("Inventário").orElseGet(() -> genreRepository.save(
                new Genre("Inventário")));
        Author author = authorRepository.save(new Author("Autora Inventário", "Biografia", null));
        String isbn = TestData.randomIsbn13();
        bookRepository.save(new Book(isbn, "Livro com exemplares", null, genre, List.of(author), null));
        return isbn;
    }

    private DomainEventEnvelope<JsonNode> lossEvent(String type, UUID sagaId, BookCopy copy, String lendingNumber) {
        ObjectNode payload = objectMapper.createObjectNode()
                .put("sagaId", sagaId.toString())
                .put("isbn", copy.getIsbn())
                .put("copyId", copy.getCopyId());
        if (lendingNumber != null) {
            payload.put("lendingNumber", lendingNumber);
        }
        return TestData.event(type, "lms-lendings", sagaId, payload);
    }

    private DomainEventEnvelope<JsonNode> lendingEvent(String type, String copyId, String lendingNumber) {
        ObjectNode payload = objectMapper.createObjectNode().put("copyId", copyId);
        if (lendingNumber != null) {
            payload.put("lendingNumber", lendingNumber);
        }
        return TestData.event(type, "lms-lendings", null, payload);
    }

    private List<JsonNode> events(String eventType, String aggregatePrefix) {
        return outbox(eventType, aggregatePrefix).stream().map(e -> {
            try {
                return objectMapper.readTree(e.getPayload());
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        }).toList();
    }

    private String routingKeyOf(String eventType, String aggregatePrefix) {
        return outbox(eventType, aggregatePrefix).get(0).getRoutingKey();
    }

    private List<OutboxEvent> outbox(String eventType, String aggregatePrefix) {
        return outboxEventRepository.findByEventTypeOrderByCreatedAtAsc(eventType).stream()
                .filter(e -> e.getAggregateId().startsWith(aggregatePrefix))
                .toList();
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor librarian() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"));
    }
}
