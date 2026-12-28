package pt.psoft.g1.psoftg1;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.ServiceUnavailableException;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.CreateReaderRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderSnapshotService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxHousekeeping;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Failure paths: rejected Saga steps, overlapping Sagas, concurrent registrations and account outages. */
@SpringBootTest
@AutoConfigureMockMvc
class ReaderResilienceIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReaderService readerService;
    @Autowired
    private ReaderSnapshotService snapshotService;
    @Autowired
    private ReaderRepository readerRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private ProcessedEventRepository processedEventRepository;
    @Autowired
    private OutboxHousekeeping outboxHousekeeping;
    @Autowired
    private ReaderDomainEventsConsumer consumer;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private RabbitTemplate rabbitTemplate;
    @MockBean
    private ReaderAccountClient accountClient;

    @BeforeEach
    void cleanState() {
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
        readerRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM reader_number_sequences");
    }

    @Test
    void lossOfAnUnknownReaderPublishesTheFailureEventOnce() throws Exception {
        UUID sagaId = UUID.randomUUID();
        String json = event(UUID.randomUUID(), "BookCopyLossReported", Instant.now(),
                Map.of("sagaId", sagaId, "readerNumber", "2026/999", "lendingNumber", "2026/1"));

        consumer.onSagaEventMessage(json);
        consumer.onSagaEventMessage(json);

        List<OutboxEvent> failures = events("ReaderBlockFailed");
        assertEquals(1, failures.size());
        assertEquals(sagaId, failures.get(0).getCorrelationId());
        assertTrue(failures.get(0).getPayload().contains("Reader not found: 2026/999"));
        assertEquals(0, events("ReaderBlocked").size());
        assertEquals(1, processedEventRepository.count());
    }

    @Test
    void genreConsolidationWithoutTargetPublishesTheFailureEvent() throws Exception {
        consumer.onGenreEventMessage(event(UUID.randomUUID(), "GenreConsolidationRequested", Instant.now(),
                Map.of("sagaId", UUID.randomUUID(), "sourceGenre", "Sci-Fi", "targetGenre", " ")));

        assertEquals(1, events("GenreConsolidationReadersFailed").size());
        assertEquals(0, events("GenreConsolidationReadersUpdated").size());
    }

    @Test
    void malformedMessagesAreRejectedInsteadOfDropped() {
        assertThrows(IllegalArgumentException.class, () -> consumer.onSagaEventMessage("not json"));
        assertThrows(IllegalArgumentException.class, () -> consumer.onUserEventMessage("{\"eventType\":\"UserUpdated\"}"));
        assertEquals(0, processedEventRepository.count());
    }

    @Test
    void cancellingOneLossKeepsTheReaderBlockedByTheOther() throws Exception {
        ReaderDetails reader = saveReader(1, "ana@mail.com", "Ana Silva");
        UUID sagaA = UUID.randomUUID();
        UUID sagaB = UUID.randomUUID();
        for (UUID saga : List.of(sagaA, sagaB)) {
            consumer.onSagaEventMessage(event(UUID.randomUUID(), "BookCopyLossReported", Instant.now(),
                    Map.of("sagaId", saga, "readerNumber", reader.getReaderNumber(), "lendingNumber", "2026/1")));
        }

        cancelLoss(sagaA, reader);
        assertTrue(readerRepository.findByUsername("ana@mail.com").orElseThrow().isBlockedForLending());
        assertLastReaderUpdatedSaysBlocked(true, 1);

        cancelLoss(sagaB, reader);
        assertLastReaderUpdatedSaysBlocked(false, 2);
        assertFalse(readerRepository.findByUsername("ana@mail.com").orElseThrow().isBlockedForLending());
        assertEquals(2, events("ReaderBlocked").size());
    }

    @Test
    void userUpdatedFollowsUsernameChangesAndIgnoresOlderEvents() throws Exception {
        saveReader(1, "old@mail.com", "Old Name");
        Instant now = Instant.now();
        consumer.onUserEventMessage(event(UUID.randomUUID(), "UserUpdated", now,
                Map.of("username", "new@mail.com", "previousUsername", "old@mail.com", "fullName", "New Name")));
        Long versionAfterRename = readerRepository.findByUsername("new@mail.com").orElseThrow().getVersion();

        consumer.onUserEventMessage(event(UUID.randomUUID(), "UserUpdated", now.minusSeconds(60),
                Map.of("username", "new@mail.com", "previousUsername", "new@mail.com", "fullName", "Stale Name")));
        consumer.onUserEventMessage(event(UUID.randomUUID(), "UserUpdated", now.plusSeconds(1),
                Map.of("username", "new@mail.com", "previousUsername", "new@mail.com", "fullName", "New Name")));

        ReaderDetails reader = readerRepository.findByUsername("new@mail.com").orElseThrow();
        assertEquals("New Name", reader.getFullName());
        assertEquals(versionAfterRename, reader.getVersion(), "an event that changes nothing must keep the ETag");
        assertEquals(1, events("ReaderUpdated").size());
        assertTrue(readerRepository.findByUsername("old@mail.com").isEmpty());
    }

    @Test
    void concurrentRegistrationsGetConsecutiveNumbers() throws Exception {
        int registrations = 12;
        ExecutorService pool = Executors.newFixedThreadPool(registrations);
        List<Future<ReaderDetails>> futures = new ArrayList<>();
        for (int i = 0; i < registrations; i++) {
            CreateReaderRequest request = request("reader" + i + "@mail.com");
            futures.add(pool.submit(() -> readerService.create(request, null)));
        }
        List<String> numbers = new ArrayList<>();
        for (Future<ReaderDetails> future : futures) {
            numbers.add(future.get().getReaderNumber());
        }
        pool.shutdown();

        int year = LocalDate.now().getYear();
        Set<String> expected = IntStream.rangeClosed(1, registrations).mapToObj(n -> year + "/" + n)
                .collect(Collectors.toSet());
        assertEquals(expected, Set.copyOf(numbers));
        assertEquals(registrations, events("ReaderRegistered").size());
    }

    @Test
    void numberingContinuesAfterReadersThatPredateTheSequence() {
        saveReader(41, "existing@mail.com", "Existing Reader");

        assertEquals(LocalDate.now().getYear() + "/42",
                readerService.create(request("next@mail.com"), null).getReaderNumber());
    }

    @Test
    void registrationRefusedLocallyNeverCreatesTheAccount() throws Exception {
        mockMvc.perform(registration("young@mail.com").param("birthDate", LocalDate.now().toString()))
                .andExpect(status().is4xxClientError());
        mockMvc.perform(multipart("/api/readers").param("username", "nopass@mail.com").param("fullName", "No Pass")
                .param("birthDate", "1999-03-15").param("phoneNumber", "912345678").param("gdpr", "true"))
                .andExpect(status().isBadRequest());

        verify(accountClient, never()).registerReader(any(), any(), any());
        assertEquals(0, readerRepository.count());
    }

    @Test
    void accountOutageOrConflictLeavesNoReaderBehind() throws Exception {
        doThrow(new ServiceUnavailableException("down", null)).when(accountClient).registerReader(any(), any(), any());
        mockMvc.perform(registration("a@mail.com").param("birthDate", "1999-03-15"))
                .andExpect(status().isServiceUnavailable()).andExpect(header().exists(HttpHeaders.RETRY_AFTER));

        doThrow(new ConflictException("exists")).when(accountClient).registerReader(any(), any(), any());
        mockMvc.perform(registration("a@mail.com").param("birthDate", "1999-03-15")).andExpect(status().isConflict());

        assertEquals(0, readerRepository.count());
        assertEquals(0, events("ReaderRegistered").size());
    }

    /** More readers than one page (100). The date makes any real event of the reader win over the snapshot. */
    @Test
    void snapshotRepublishesEveryReaderAsOlderThanAnyRealEvent() throws Exception {
        int readers = 101;
        for (int i = 1; i <= readers; i++) {
            saveReader(i, "reader" + i + "@mail.com", "Reader " + i);
        }

        assertEquals(readers, snapshotService.republishAll());

        List<OutboxEvent> updated = events("ReaderUpdated");
        assertEquals(readers, updated.size());
        assertEquals(readers, updated.stream().map(OutboxEvent::getAggregateId).distinct().count());
        assertEquals("readers.reader.updated", updated.get(0).getRoutingKey());
        var event = objectMapper.readTree(updated.get(0).getPayload());
        assertEquals("1970-01-01T00:00:00Z", event.path("occurredAt").asText());
        assertEquals("ACTIVE", event.path("payload").path("membershipStatus").asText());
    }

    @Test
    void retentionPurgesOnlyOldPublishedRows() {
        readerService.create(request("a@mail.com"), null);
        readerService.create(request("b@mail.com"), null);
        jdbcTemplate.update("UPDATE outbox_events SET status = 'PUBLISHED', published_at = ? WHERE id = "
                + "(SELECT MIN(id) FROM outbox_events)",
                java.sql.Timestamp.from(Instant.now().minusSeconds(8 * 86_400L)));

        outboxHousekeeping.refreshBacklog();
        outboxHousekeeping.purgeOldRows();

        assertEquals(1, outboxEventRepository.count());
    }

    /** What lms-lendings copies after a cancelled loss. */
    private void assertLastReaderUpdatedSaysBlocked(boolean blocked, int expectedEvents) throws Exception {
        List<OutboxEvent> updated = events("ReaderUpdated");
        assertEquals(expectedEvents, updated.size());
        OutboxEvent last = updated.get(updated.size() - 1);
        assertEquals("readers.reader.updated", last.getRoutingKey());
        assertEquals(blocked, objectMapper.readTree(last.getPayload())
                .path("payload").path("blockedForLending").asBoolean(!blocked));
    }

    private void cancelLoss(UUID sagaId, ReaderDetails reader) throws Exception {
        consumer.onSagaEventMessage(event(UUID.randomUUID(), "BookCopyLossCancelled", Instant.now(),
                Map.of("sagaId", sagaId, "readerNumber", reader.getReaderNumber())));
    }

    private List<OutboxEvent> events(String type) {
        return outboxEventRepository.findByEventTypeOrderByCreatedAtAsc(type);
    }

    private ReaderDetails saveReader(int number, String username, String fullName) {
        return readerRepository.save(new ReaderDetails(number, username, fullName, "1998-05-10", "919999999",
                true, true, false, null, List.of("Romance")));
    }

    private static CreateReaderRequest request(String username) {
        CreateReaderRequest request = new CreateReaderRequest();
        request.setUsername(username);
        request.setPassword("StrongPass1!");
        request.setFullName("Some Reader");
        request.setBirthDate("1998-05-10");
        request.setPhoneNumber("919999999");
        request.setGdpr(true);
        return request;
    }

    private static MockHttpServletRequestBuilder registration(String username) {
        return multipart("/api/readers").param("username", username).param("password", "StrongPass1!")
                .param("fullName", "Some Reader").param("phoneNumber", "912345678").param("gdpr", "true");
    }

    private String event(UUID eventId, String type, Instant occurredAt, Map<String, ?> payload) throws Exception {
        return objectMapper.writeValueAsString(Map.of("eventId", eventId, "eventType", type, "eventVersion", 1,
                "occurredAt", occurredAt, "producer", "test", "payload", payload));
    }
}
