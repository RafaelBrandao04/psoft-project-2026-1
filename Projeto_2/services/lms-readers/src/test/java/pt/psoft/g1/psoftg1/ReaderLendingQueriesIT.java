package pt.psoft.g1.psoftg1;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.LendingNotificationEventConsumer;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderLendingGenreAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderLendingRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The three P1 endpoints that need lendings, answered from the local copy fed by the lms-lendings events. */
@SpringBootTest
@AutoConfigureMockMvc
class ReaderLendingQueriesIT {

    private static final String ISBN = "9789720706386";
    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReaderRepository readerRepository;
    @Autowired
    private ReaderLendingRepository lendingRepository;
    @Autowired
    private ReaderLendingGenreAuditRepository genreAuditRepository;
    @Autowired
    private ProcessedEventRepository processedEventRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private LendingNotificationEventConsumer lendingConsumer;
    @Autowired
    private ReaderDomainEventsConsumer domainConsumer;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private ReaderAccountClient accountClient;

    private String ana;
    private String rui;

    @BeforeEach
    void cleanState() {
        genreAuditRepository.deleteAll();
        lendingRepository.deleteAll();
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
        readerRepository.deleteAll();
        ana = saveReader(1, "ana@mail.com");
        rui = saveReader(2, "rui@mail.com");
    }

    @Test
    void lendingsHaveTheP1FieldsAndTheReturnedFilter() throws Exception {
        create("2026/1", ana, "Romance", TODAY.minusDays(20), TODAY.minusDays(5));
        create("2026/2", ana, "Romance", TODAY, TODAY.plusDays(15));
        lending("LendingReturned", "2026/1", ana, Map.of("returnedDate", TODAY.minusDays(3).toString(),
                "daysDelayed", 2, "fineValueInCents", 100));

        lendings(ana, librarian()).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].lendingNumber").value("2026/1"))
                .andExpect(jsonPath("$[0].bookTitle").value("Os Maias"))
                .andExpect(jsonPath("$[0].startDate").value(TODAY.minusDays(20).toString()))
                .andExpect(jsonPath("$[0].returnedDate").value(TODAY.minusDays(3).toString()))
                .andExpect(jsonPath("$[0].daysOverdue").value(2))
                .andExpect(jsonPath("$[0].fineValueInCents").value(100))
                .andExpect(jsonPath("$[0]._links.self.href", endsWith("/api/lendings/2026/1")))
                .andExpect(jsonPath("$[0]._links.book.href", endsWith("/api/books/" + ISBN)))
                .andExpect(jsonPath("$[0]._links.reader.href", endsWith("/api/readers/" + ana)))
                .andExpect(jsonPath("$[1].daysUntilReturn").value(15))
                .andExpect(jsonPath("$[1].returnedDate").value(nullValue()));
        mockMvc.perform(get("/api/readers/" + ana + "/lendings").param("isbn", ISBN).param("returned", "false")
                .with(librarian())).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].lendingNumber").value("2026/2"));
        mockMvc.perform(get("/api/readers/" + ana + "/lendings").param("isbn", "9780000000000").with(librarian()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/readers/" + ana + "/lendings").with(librarian()))
                .andExpect(status().isBadRequest());
        lendings("1999/9", librarian()).andExpect(status().isNotFound());
    }

    /** RF3: the reported loss ends the lending in the copy; its cancellation brings it back. */
    @Test
    void aLostCopyEndsTheLendingUntilTheSagaIsCancelled() throws Exception {
        create("2026/1", ana, "Romance", TODAY.minusDays(20), TODAY.minusDays(5));
        lendings(ana, librarian()).andExpect(jsonPath("$[0].lostDate").doesNotExist())
                .andExpect(jsonPath("$[0].daysOverdue").value(5));
        Map<String, Object> loss = Map.of("sagaId", UUID.randomUUID(), "lendingNumber", "2026/1", "readerNumber", ana);

        domainConsumer.onSagaEventMessage(event("BookCopyLossReported", loss,
                TODAY.minusDays(3).atTime(12, 0).toInstant(ZoneOffset.UTC)));

        lendings(ana, librarian()).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lostDate").value(TODAY.minusDays(3).toString()))
                .andExpect(jsonPath("$[0].returnedDate").value(nullValue()))
                .andExpect(jsonPath("$[0].daysOverdue").value(2))
                .andExpect(jsonPath("$[0].fineValueInCents").value(100));

        domainConsumer.onSagaEventMessage(event("BookCopyLossCancelled", loss));

        lendings(ana, librarian()).andExpect(jsonPath("$[0].lostDate").doesNotExist())
                .andExpect(jsonPath("$[0].daysOverdue").value(5));
    }

    @Test
    void aReaderOnlySeesTheirOwnLendingsAndNoRankings() throws Exception {
        create("2026/1", ana, "Romance", TODAY, TODAY.plusDays(15));

        lendings(ana, reader("ana@mail.com")).andExpect(status().isOk());
        lendings(ana, reader("rui@mail.com")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/readers/top5").with(reader("ana@mail.com"))).andExpect(status().isForbidden());
        topByGenre("Romance", TODAY, TODAY, reader("ana@mail.com")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/readers/top5")).andExpect(status().isUnauthorized());
    }

    @Test
    void rankingsOrderByLendingsAndStopAtFive() throws Exception {
        mockMvc.perform(get("/api/readers/top5").with(librarian())).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        int number = 1;
        create("2026/" + number++, ana, "Romance", TODAY, TODAY.plusDays(15));
        for (int i = 0; i < 2; i++) {
            create("2026/" + number++, rui, "Romance", TODAY.minusDays(i), TODAY.plusDays(15));
        }
        create("2026/" + number++, rui, "Drama", TODAY, TODAY.plusDays(15));
        for (int seq = 3; seq <= 7; seq++) {
            create("2026/" + number++, saveReader(seq, "r" + seq + "@mail.com"), "Drama", TODAY, TODAY.plusDays(15));
        }

        mockMvc.perform(get("/api/readers/top5").with(librarian())).andExpect(jsonPath("$.items", hasSize(5)))
                .andExpect(jsonPath("$.items[0].readerNumber").value(rui));
        topByGenre("Romance", TODAY.minusDays(1), TODAY, librarian()).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].readerView.readerNumber").value(rui))
                .andExpect(jsonPath("$.items[0].lendingCount").value(2))
                .andExpect(jsonPath("$.items[1].lendingCount").value(1));
        topByGenre("Romance", TODAY.minusDays(1), TODAY.minusDays(1), librarian())
                .andExpect(jsonPath("$.items", hasSize(1)));
        topByGenre("Poesia", TODAY, TODAY, librarian()).andExpect(status().isNotFound());
        topByGenre("Romance", TODAY, TODAY.minusDays(1), librarian()).andExpect(status().isBadRequest());
    }

    @Test
    void eventsOutOfOrderReachTheSameState() throws Exception {
        lending("LendingReturned", "2026/1", ana, Map.of("returnedDate", TODAY.toString()));
        lending("LendingRenewed", "2026/1", ana, Map.of("limitDate", TODAY.plusDays(30).toString()));
        lendings(ana, librarian()).andExpect(status().isNotFound());

        create("2026/1", ana, "Romance", TODAY.minusDays(2), TODAY.plusDays(15));

        lendings(ana, librarian()).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].limitDate").value(TODAY.plusDays(30).toString()))
                .andExpect(jsonPath("$[0].returnedDate").value(TODAY.toString()));
    }

    @Test
    void genreConsolidationMovesTheRankingAndItsCompensationRestoresOnlyWhatChanged() throws Exception {
        create("2026/1", ana, "Sci-Fi", TODAY, TODAY.plusDays(15));
        create("2026/2", rui, "Ficção", TODAY, TODAY.plusDays(15));
        UUID saga = UUID.randomUUID();
        Map<String, Object> payload = Map.of("sagaId", saga, "sourceGenre", "Sci-Fi", "targetGenre", "Ficção");

        domainConsumer.onGenreEventMessage(event("GenreConsolidationRequested", payload));
        topByGenre("Sci-Fi", TODAY, TODAY, librarian()).andExpect(status().isNotFound());
        topByGenre("Ficção", TODAY, TODAY, librarian()).andExpect(jsonPath("$.items", hasSize(2)));

        domainConsumer.onGenreEventMessage(event("GenreConsolidationCancelled", payload));
        topByGenre("Sci-Fi", TODAY, TODAY, librarian()).andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].readerView.readerNumber").value(ana));
        topByGenre("Ficção", TODAY, TODAY, librarian()).andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].readerView.readerNumber").value(rui));
    }

    @Test
    void anInvalidEventChangesNothing() {
        assertThrows(IllegalArgumentException.class,
                () -> lending("LendingReturned", "2026/1", ana, Map.of("returnedDate", "amanhã")));
        assertThrows(IllegalArgumentException.class, () -> lending("LendingRenewed", "", ana, Map.of()));

        assertEquals(0, lendingRepository.count());
        assertEquals(0, processedEventRepository.count());
    }

    private void create(String number, String readerNumber, String genre, LocalDate start, LocalDate limit)
            throws Exception {
        lending("LendingCreated", number, readerNumber, Map.of("isbn", ISBN, "genre", genre,
                "startDate", start.toString(), "limitDate", limit.toString(), "finePerDayInCents", 50));
    }

    private void lending(String type, String number, String readerNumber, Map<String, Object> fields)
            throws Exception {
        Map<String, Object> payload = new HashMap<>(fields);
        payload.putAll(Map.of("lendingNumber", number, "readerNumber", readerNumber, "bookTitle", "Os Maias"));
        lendingConsumer.onLendingEventMessage(event(type, payload));
    }

    private String event(String type, Map<String, ?> payload) throws Exception {
        return event(type, payload, Instant.now());
    }

    private String event(String type, Map<String, ?> payload, Instant occurredAt) throws Exception {
        return objectMapper.writeValueAsString(Map.of("eventId", UUID.randomUUID(), "eventType", type,
                "eventVersion", 1, "occurredAt", occurredAt, "producer", "test", "payload", payload));
    }

    private ResultActions lendings(String readerNumber, JwtRequestPostProcessor user) throws Exception {
        return mockMvc.perform(get("/api/readers/" + readerNumber + "/lendings").param("isbn", ISBN).with(user));
    }

    private ResultActions topByGenre(String genre, LocalDate start, LocalDate end, JwtRequestPostProcessor user)
            throws Exception {
        return mockMvc.perform(get("/api/readers/top5ByGenre").param("genre", genre)
                .param("startDate", start.toString()).param("endDate", end.toString()).with(user));
    }

    private String saveReader(int number, String username) {
        return readerRepository.save(new ReaderDetails(number, username, "Some Reader", "1998-05-10", "919999999",
                true, true, false, null, List.of("Romance"))).getReaderNumber();
    }

    private static JwtRequestPostProcessor librarian() {
        return user("maria@mail.com", "LIBRARIAN");
    }

    private static JwtRequestPostProcessor reader(String username) {
        return user(username, "READER");
    }

    private static JwtRequestPostProcessor user(String username, String role) {
        return jwt().jwt(token -> token.subject("1," + username))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
