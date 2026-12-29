package pt.psoft.g1.psoftg1.catalogquery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.LendingFactDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelMarker;
import pt.psoft.g1.psoftg1.catalogquery.model.ReaderInterestsDocument;
import pt.psoft.g1.psoftg1.catalogquery.projection.LibraryActivityConsumer;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The statistics and suggestions of P1 on the query side: the events of lms-lendings and lms-readers go in through the
 * consumer, as the listener would deliver them, and the answers come out of the endpoints, on a real MongoDB.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "lms.read-model.check-interval=PT1H")
@AutoConfigureMockMvc
@ActiveProfiles("query")
class LibraryStatisticsIT {

    private static final String MAX = "9782826012092";
    private static final String MAIAS = "9789720049576";
    private static final String AMOR = "9789720046711";
    private static final LocalDate TODAY = LocalDate.now();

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
    private LibraryActivityConsumer consumer;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void catalogue() {
        List.of(BookDocument.class, LendingFactDocument.class, ReaderInterestsDocument.class, ReadModelMarker.class)
                .forEach(mongo::dropCollection);
        book(MAX, "O Inspetor Max", "Infantil", "Ana Pereira", 1L);
        book(MAIAS, "Os Maias", "Romance", "Eça de Queirós", 2L);
        book(AMOR, "Amor de Perdição", "Romance", "Camilo Castelo Branco", 3L);
    }

    @Test
    void lendingEventsCanBeRepeatedAndArriveInAnyOrder() {
        returned("2026/1", MAX, TODAY);
        lent("2026/1", MAX, TODAY.minusDays(10));
        lent("2026/1", MAX, TODAY.minusDays(10));
        returned("2026/1", MAX, TODAY);

        List<LendingFactDocument> facts = mongo.findAll(LendingFactDocument.class);
        assertThat(facts).hasSize(1);
        assertThat(facts.get(0).getReturnedDay() - facts.get(0).getStartDay()).isEqualTo(10);
        assertThat(facts.get(0).getStartMonth()).isEqualTo(YearMonth.from(TODAY.minusDays(10)).toString());
    }

    @Test
    void theHistoryIsCompleteOnlyAfterItsLastPageAndDoesNotCountALendingTwice() throws Exception {
        lent("2026/1", MAX, TODAY.minusDays(1));
        history(false, "{\"lendingNumber\":\"2026/1\",\"isbn\":\"" + MAX + "\",\"startDate\":\"" + TODAY.minusDays(1)
                + "\",\"returnedDate\":null}");
        assertThat(mongo.findById(ReadModelMarker.LENDING_HISTORY, ReadModelMarker.class)).isNull();

        history(true, "{\"lendingNumber\":\"2025/9\",\"isbn\":\"" + MAX + "\",\"startDate\":\"" + TODAY.minusDays(9)
                + "\",\"returnedDate\":\"" + TODAY.minusDays(4) + "\"}");
        assertThat(mongo.findById(ReadModelMarker.LENDING_HISTORY, ReadModelMarker.class)).isNotNull();

        librarian("/api/books/top5").andExpect(jsonPath("$.items[0].lendingCount").value(2));
        // the active lending has no duration yet
        librarian("/api/books/" + MAX + "/avgDuration").andExpect(jsonPath("$.averageLendingDuration").value(5.0));
    }

    @Test
    void anEventWithoutTheDataItNeedsIsRefusedInsteadOfCountedWrong() {
        assertThatThrownBy(() -> event("LendingCreated", "{\"lendingNumber\":\"2026/1\",\"isbn\":\"" + MAX + "\"}"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("startDate");
        assertThatThrownBy(() -> event("LendingReturned",
                "{\"lendingNumber\":\"2026/1\",\"isbn\":\"" + MAX + "\",\"returnedDate\":\"ontem\"}"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ontem");
        event("LendingRenewed", "{}");
        assertThat(mongo.findAll(LendingFactDocument.class)).isEmpty();
    }

    @Test
    void theTopBooksAreTheMostLentOfTheLastYear() throws Exception {
        librarian("/api/books/top5").andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(0)));

        lent("2026/1", MAIAS, TODAY.minusDays(3));
        lent("2026/2", MAIAS, TODAY.minusYears(1).plusDays(1));
        lent("2026/3", MAX, TODAY);
        // a year ago or more: only counts for the authors
        lent("2025/1", AMOR, TODAY.minusYears(1));
        lent("2025/2", AMOR, TODAY.minusYears(2));
        lent("2025/3", AMOR, TODAY.minusYears(3));
        // the book has not reached the read model yet
        lent("2026/4", "9780000000000", TODAY);

        librarian("/api/books/top5")
                .andExpect(jsonPath("$.items[*].bookView.isbn", contains(MAIAS, MAX)))
                .andExpect(jsonPath("$.items[*].lendingCount", contains(2, 1)));
        reader("/api/authors/top5")
                .andExpect(jsonPath("$.items[*].authorName",
                        contains("Camilo Castelo Branco", "Eça de Queirós", "Ana Pereira")))
                .andExpect(jsonPath("$.items[*].lendingCount", contains(3, 2, 1)));
    }

    @Test
    void onlyFiveBooksAndAuthorsAreShown() throws Exception {
        for (int i = 1; i <= 6; i++) {
            book("isbn-" + i, "Livro " + i, "Género " + i, "Autor " + i, 10L + i);
            for (int n = 0; n < i; n++) {
                lent("2026/" + i + n, "isbn-" + i, TODAY);
            }
        }
        librarian("/api/books/top5").andExpect(jsonPath("$.items[*].lendingCount", contains(6, 5, 4, 3, 2)));
        reader("/api/authors/top5").andExpect(jsonPath("$.items[*].lendingCount", contains(6, 5, 4, 3, 2)));
        librarian("/api/genres/top5").andExpect(jsonPath("$.items", hasSize(5)));
    }

    @Test
    void theTopGenresAreTheOnesWithMostBooks() throws Exception {
        librarian("/api/genres/top5")
                .andExpect(jsonPath("$.items[*].genreView.genre", contains("Romance", "Infantil")))
                .andExpect(jsonPath("$.items[*].bookCount", contains(2, 1)));
    }

    @Test
    void theAverageDurationOfABookCountsOnlyItsReturnedLendings() throws Exception {
        librarian("/api/books/" + MAX + "/avgDuration").andExpect(status().isOk())
                .andExpect(jsonPath("$.book.title").value("O Inspetor Max"))
                .andExpect(jsonPath("$.averageLendingDuration").doesNotExist());

        lending("2026/1", MAX, TODAY.minusDays(10), 5);
        lending("2026/2", MAX, TODAY.minusDays(10), 10);
        lent("2026/3", MAX, TODAY.minusDays(10));
        lending("2026/4", MAIAS, TODAY.minusDays(10), 1);

        librarian("/api/books/" + MAX + "/avgDuration").andExpect(jsonPath("$.averageLendingDuration").value(7.5));
        librarian("/api/books/9780000000000/avgDuration").andExpect(status().isNotFound());
    }

    @Test
    void lendingsPerMonthAreGroupedByGenreInTheLastTwelveMonths() throws Exception {
        librarian("/api/genres/lendingsPerMonthLastTwelveMonths").andExpect(status().isNotFound());

        YearMonth current = YearMonth.from(TODAY);
        YearMonth previous = current.minusMonths(1);
        lent("2026/1", MAX, TODAY);
        lent("2026/2", MAIAS, TODAY);
        lent("2026/3", AMOR, TODAY);
        lent("2026/4", MAX, previous.atDay(1));
        lent("2025/1", MAX, TODAY.minusMonths(12).minusDays(1));

        librarian("/api/genres/lendingsPerMonthLastTwelveMonths")
                .andExpect(jsonPath("$.items[*].month", contains(previous.getMonthValue(), current.getMonthValue())))
                .andExpect(jsonPath("$.items[1].year").value(current.getYear()))
                .andExpect(jsonPath("$.items[1].lendingsCount[*].genre", contains("Infantil", "Romance")))
                .andExpect(jsonPath("$.items[1].lendingsCount[*].value", contains(1, 2)));
    }

    @Test
    void averageDurationsPerMonthAcceptThePathsAndNamesOfP1() throws Exception {
        lending("2024/1", MAX, LocalDate.of(2024, 1, 31), 4);
        lending("2024/2", MAIAS, LocalDate.of(2024, 2, 1), 5);
        lending("2024/3", AMOR, LocalDate.of(2024, 2, 10), 5);
        lending("2024/4", MAIAS, LocalDate.of(2024, 2, 29), 6);
        lent("2024/5", MAIAS, LocalDate.of(2024, 2, 5));
        lending("2024/6", MAX, LocalDate.of(2024, 3, 1), 9);

        librarian("/api/genres/lendingsAverageDurationPerMonth?startDate=2024-01-31&endDate=2024-02-29")
                .andExpect(jsonPath("$.items[*].month", contains(1, 2)))
                .andExpect(jsonPath("$.items[0].durationAverages[0].value").value(4.0))
                .andExpect(jsonPath("$.items[1].durationAverages[*].genre", contains("Romance")))
                .andExpect(jsonPath("$.items[1].durationAverages[0].value").value(5.3));
        librarian("/api/genres/avgLendings?start=2024-03-01&end=2024-03-31&period=month")
                .andExpect(jsonPath("$.items[0].durationAverages[0].value").value(9.0));

        librarian("/api/genres/avgLendings?start=2023-01-01&end=2023-12-31").andExpect(status().isNotFound());
        librarian("/api/genres/avgLendings?start=2024-03-31&end=2024-03-01").andExpect(status().isBadRequest());
        librarian("/api/genres/avgLendings?start=01-03-2024&end=2024-03-31").andExpect(status().isBadRequest());
        librarian("/api/genres/avgLendings?start=2024-03-01").andExpect(status().isBadRequest());
        librarian("/api/genres/avgLendings?start=2024-03-01&end=2024-03-31&period=week")
                .andExpect(status().isBadRequest());
    }

    @Test
    void averageLendingsPerDayOfAMonthArePaginatedByGenre() throws Exception {
        for (int day = 1; day <= 3; day++) {
            lent("2024/" + day, MAX, LocalDate.of(2024, 2, day));
        }
        lent("2024/4", MAIAS, LocalDate.of(2024, 2, 29));
        lent("2024/5", MAIAS, LocalDate.of(2024, 3, 1));

        averageLendings("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"year\":2024,\"month\":2}}")
                .andExpect(jsonPath("$.items[*].genre", contains("Infantil", "Romance")))
                .andExpect(jsonPath("$.items[*].value", contains(0.1, 0.0)));
        averageLendings("{\"page\":{\"number\":2,\"limit\":1},\"query\":{\"year\":2024,\"month\":2}}")
                .andExpect(jsonPath("$.items[*].genre", contains("Romance")));
        averageLendings("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"year\":2024,\"month\":13}}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void theSuggestionsFollowTheInterestsOfTheAuthenticatedReader() throws Exception {
        book("9789720000001", "A Cidade e as Serras", "Romance", "Eça de Queirós", 2L);
        suggestions("manuel@gmail.com").andExpect(status().isNotFound());

        interests(1L, "Romance", "Infantil");
        suggestions("manuel@gmail.com")
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store, private"))
                // at most 2 per genre, by title
                .andExpect(jsonPath("$.items[*].title",
                        contains("A Cidade e as Serras", "Amor de Perdição", "O Inspetor Max")));

        interests(3L, "Infantil");
        // late and repeated events do not bring the old interests back
        interests(2L, "Romance");
        interests(3L, "Romance");
        suggestions("Manuel@gmail.com").andExpect(jsonPath("$.items[*].isbn", contains(MAX)));

        interests(4L);
        suggestions("manuel@gmail.com").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/suggestions")).andExpect(status().isUnauthorized());
    }

    @Test
    void aReaderEventOfAPreviousVersionOfLmsReadersIsIgnored() {
        event("ReaderUpdated", "{\"readerNumber\":\"2026/1\",\"username\":\"manuel@gmail.com\"}");
        assertThat(mongo.findAll(ReaderInterestsDocument.class)).isEmpty();
    }

    @Test
    void aConsolidatedGenreIsRenamedInTheInterestsWithoutDuplicates() throws Exception {
        interests(1L, "Infantil", "Romance", "Infantil e Juvenil");
        event("GenreConsolidated", "{\"sourceGenre\":\"infantil\",\"targetGenre\":\"Romance\"}");

        ReaderInterestsDocument reader = mongo.findById("2026/1", ReaderInterestsDocument.class);
        assertThat(reader.getInterests()).containsExactly("Romance", "Infantil e Juvenil");
        assertThat(reader.getVersion()).as("still the version of lms-readers").isEqualTo(1L);
    }

    @Test
    void theStatisticsKeepTheRolesOfP1() throws Exception {
        for (String path : List.of("/api/books/top5", "/api/books/" + MAX + "/avgDuration", "/api/genres/top5",
                "/api/genres/lendingsPerMonthLastTwelveMonths", "/api/genres/avgLendings",
                "/api/genres/lendingsAverageDurationPerMonth")) {
            reader(path).andExpect(status().isForbidden());
        }
        librarian("/api/authors/top5").andExpect(status().isForbidden());
        mockMvc.perform(post("/api/genres/avgLendingsPerGenre").with(as("ROLE_READER"))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }

    private void book(String isbn, String title, String genre, String author, long authorNumber) {
        BookDocument book = new BookDocument();
        book.setIsbn(isbn);
        book.setTitle(title);
        book.setGenre(genre);
        book.setAuthors(List.of(new BookDocument.AuthorRef(authorNumber, author)));
        book.setVersion(0L);
        mongo.save(book);
    }

    private void lending(String number, String isbn, LocalDate start, int days) {
        lent(number, isbn, start);
        returned(number, isbn, start.plusDays(days));
    }

    private void lent(String number, String isbn, LocalDate start) {
        event("LendingCreated", "{\"lendingNumber\":\"" + number + "\",\"isbn\":\"" + isbn + "\",\"startDate\":\""
                + start + "\"}");
    }

    private void returned(String number, String isbn, LocalDate date) {
        event("LendingReturned", "{\"lendingNumber\":\"" + number + "\",\"isbn\":\"" + isbn
                + "\",\"returnedDate\":\"" + date + "\"}");
    }

    private void history(boolean last, String lendings) {
        event("LendingHistorySnapshot", "{\"page\":1,\"last\":" + last + ",\"lendings\":[" + lendings + "]}");
    }

    private void interests(long version, String... genres) {
        String list = genres.length == 0 ? "" : "\"" + String.join("\",\"", genres) + "\"";
        event("ReaderUpdated", "{\"readerNumber\":\"2026/1\",\"username\":\"Manuel@gmail.com\",\"interests\":["
                + list + "],\"version\":" + version + "}");
    }

    private void event(String type, String payload) {
        try {
            consumer.handle(DomainEventEnvelope.<JsonNode>builder().eventId(UUID.randomUUID()).eventType(type)
                    .eventVersion(1).occurredAt(Instant.now()).payload(objectMapper.readTree(payload)).build());
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ResultActions averageLendings(String body) throws Exception {
        return mockMvc.perform(post("/api/genres/avgLendingsPerGenre").with(as("ROLE_LIBRARIAN"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions suggestions(String username) throws Exception {
        return mockMvc.perform(get("/api/books/suggestions").with(jwt().jwt(j -> j.subject("9," + username))
                .authorities(new SimpleGrantedAuthority("ROLE_READER"))));
    }

    private ResultActions librarian(String path) throws Exception {
        return mockMvc.perform(get(path).with(as("ROLE_LIBRARIAN")));
    }

    private ResultActions reader(String path) throws Exception {
        return mockMvc.perform(get(path).with(as("ROLE_READER")));
    }

    private static RequestPostProcessor as(String role) {
        return jwt().authorities(new SimpleGrantedAuthority(role));
    }
}
