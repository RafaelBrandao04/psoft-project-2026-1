package pt.psoft.g1.psoftg1;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.LendingNotificationEventConsumer;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.notifications.EmailNotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.notifications.SmsNotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.notifications.WebhookNotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.GenreConsolidationAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxRelay;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxStatus;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LMSReadersIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private GenreConsolidationAuditRepository auditRepository;

    @Autowired
    private OutboxRelay outboxRelay;

    @Autowired
    private LendingNotificationEventConsumer lendingNotificationEventConsumer;

    @Autowired
    private ReaderDomainEventsConsumer readerDomainEventsConsumer;

    @Autowired
    private EmailNotificationSender emailSender;

    @Autowired
    private SmsNotificationSender smsSender;

    @Autowired
    private WebhookNotificationSender webhookSender;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @MockBean
    private ReaderAccountClient accountClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${jwt.public.key}")
    private RSAPublicKey rsaPublicKey;

    @Value("classpath:rsa.private.key")
    private RSAPrivateKey rsaPrivateKey;

    @BeforeEach
    void cleanState() {
        jdbcTemplate.update("DELETE FROM reader_closure_sagas");
        auditRepository.deleteAll();
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
        readerRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM reader_number_sequences");
        emailSender.resetMetrics();
        smsSender.resetMetrics();
        webhookSender.resetMetrics();
    }

    private String generateJwt(String subject, String roles) {
        JWK jwk = new RSAKey.Builder(rsaPublicKey).privateKey(rsaPrivateKey).build();
        JWKSource<SecurityContext> jwks = new ImmutableJWKSet<>(new JWKSet(jwk));
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(jwks);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("example.io")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .subject(subject)
                .claim("roles", roles)
                .build();
        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    @Test
    void actuatorHealthAndProbesArePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createReaderWritesOutboxAtomicallyAndRelayPublishesUsingSkipLocked() throws Exception {
        mockMvc.perform(multipart("/api/readers")
                        .param("username", "daniel@mail.com")
                        .param("password", "StrongPass1!")
                        .param("fullName", "Daniel Silva")
                        .param("birthDate", "1999-03-15")
                        .param("phoneNumber", "912345678")
                        .param("gdpr", "true")
                        .param("marketing", "true")
                        .param("thirdParty", "false")
                        .param("interestList", "Sci-Fi", "Romance"))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Location", containsString("/api/readers/" + java.time.LocalDate.now().getYear() + "/1")))
                .andExpect(jsonPath("$.email").value("daniel@mail.com"))
                .andExpect(jsonPath("$.fullName").value("Daniel Silva"))
                .andExpect(jsonPath("$.birthDate").value("1999-03-15"))
                .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"));
        verify(accountClient).registerReader("daniel@mail.com", "StrongPass1!", "Daniel Silva");

        List<OutboxEvent> events = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderRegistered");
        assertEquals(1, events.size());
        assertEquals(OutboxStatus.PENDING, events.get(0).getStatus());

        // Execute real SKIP LOCKED relay query and publish via mocked RabbitTemplate
        int published = outboxRelay.relayPendingEvents();
        assertEquals(1, published);
        OutboxEvent afterRelay = outboxEventRepository.findById(events.get(0).getId()).orElseThrow();
        assertEquals(OutboxStatus.PUBLISHED, afterRelay.getStatus());
        verify(rabbitTemplate, times(1)).send(
                eq("lms.events"), eq("readers.reader.registered"), any(Message.class), any(CorrelationData.class));

        // Verify GET /api/readers/{year}/{seq} with stateless JWT and graceful ApiNinjas fallback
        ReaderDetails saved = readerRepository.findByUsername("daniel@mail.com").orElseThrow();
        String[] parts = saved.getReaderNumber().split("/");
        String readerToken = generateJwt("10,daniel@mail.com", "READER");
        String librarianToken = generateJwt("1,librarian@mail.com", "LIBRARIAN");

        // As in P1, only the librarian looks readers up by number: a reader uses GET /api/readers
        mockMvc.perform(get("/api/readers/{year}/{seq}", parts[0], parts[1])
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/readers/{year}/{seq}", parts[0], parts[1])
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("daniel@mail.com"))
                .andExpect(jsonPath("$.quote").exists());

        // Verify PATCH /api/readers with valid If-Match updates reader (including birthDate) and enqueues ReaderUpdated
        mockMvc.perform(multipart("/api/readers")
                        .with(req -> {
                            req.setMethod("PATCH");
                            return req;
                        })
                        .header("Authorization", "Bearer " + readerToken)
                        .header("If-Match", saved.getVersion().toString())
                        .param("fullName", "Daniel Silva Atualizado")
                        .param("birthDate", "1998-07-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Daniel Silva Atualizado"))
                .andExpect(jsonPath("$.birthDate").value("1998-07-20"));
        verify(accountClient).updateOwnAccount(readerToken, null, null, "Daniel Silva Atualizado");

        // Confirm birthDate change was actually persisted in the database (not dropped by updatable = false)
        mockMvc.perform(get("/api/readers")
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Daniel Silva Atualizado"))
                .andExpect(jsonPath("$.birthDate").value("1998-07-20"));

        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderUpdated").size());
        // the consumers of the interests (lms-books-query) order the events of a reader by its version
        JsonNode registered = objectMapper.readTree(events.get(0).getPayload()).path("payload");
        JsonNode updated = objectMapper.readTree(outboxEventRepository
                .findByEventTypeOrderByCreatedAtAsc("ReaderUpdated").get(0).getPayload()).path("payload");
        assertEquals("[\"Sci-Fi\",\"Romance\"]", registered.path("interests").toString());
        assertEquals(saved.getVersion(), registered.path("version").asLong());
        assertEquals("[\"Sci-Fi\",\"Romance\"]", updated.path("interests").toString());
        assertEquals(readerRepository.findByUsername("daniel@mail.com").orElseThrow().getVersion(),
                updated.path("version").asLong());
        assertTrue(updated.path("version").asLong() > registered.path("version").asLong());

        // Verify stale If-Match returns 409 Conflict
        mockMvc.perform(multipart("/api/readers")
                        .with(req -> {
                            req.setMethod("PATCH");
                            return req;
                        })
                        .header("Authorization", "Bearer " + readerToken)
                        .header("If-Match", "0")
                        .param("fullName", "Stale Update"))
                .andExpect(status().isConflict());
        verify(accountClient, times(1)).updateOwnAccount(any(), any(), any(), any());

        // Verify Librarian local search & name query (no lms-authnusers call!)
        mockMvc.perform(get("/api/readers")
                        .param("name", "Atualizado")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value("daniel@mail.com"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/readers/search")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"name\":\"Daniel\",\"email\":\"\",\"phoneNumber\":\"\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value("daniel@mail.com"));
    }

    @Test
    void lendingEventsTriggerMultiChannelNotificationsIdempotentlyAndTolerateUnknownFields() {
        ReaderDetails reader = readerRepository.save(new ReaderDetails(
                4, "ana@mail.com", "Ana Silva", "1998-05-10", "919999999",
                true, true, false, null, List.of("Romance")));

        UUID eventId = UUID.randomUUID();
        String lendingCreatedJson = """
                {
                  "eventId": "%s",
                  "eventType": "LendingCreated",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:00:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "unknownFutureHeader": "ignored-by-tolerant-reader",
                  "payload": {
                    "lendingNumber": "2026/15",
                    "readerNumber": "%s",
                    "bookTitle": "Os Maias",
                    "isbn": "9789720706386",
                    "limitDate": "2027-01-06",
                    "extraOptionalField": true
                  }
                }
                """.formatted(eventId, eventId, reader.getReaderNumber());

        // First delivery dispatches across email, sms, and webhook
        lendingNotificationEventConsumer.onLendingEventMessage(lendingCreatedJson);
        assertEquals(1, emailSender.getSentCount());
        assertEquals(1, smsSender.getSentCount());
        assertEquals(1, webhookSender.getSentCount());

        // Duplicate at-least-once delivery with same eventId must be ignored (idempotency)
        lendingNotificationEventConsumer.onLendingEventMessage(lendingCreatedJson);
        assertEquals(1, emailSender.getSentCount());
        assertEquals(1, smsSender.getSentCount());
        assertEquals(1, webhookSender.getSentCount());

        // LendingReturned with fine + LendingOverdue also dispatch across all active P1 channels
        UUID returnedId = UUID.randomUUID();
        String lendingReturnedJson = """
                {
                  "eventId": "%s",
                  "eventType": "LendingReturned",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T09:00:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "payload": {
                    "lendingNumber": "2026/15",
                    "readerNumber": "%s",
                    "bookTitle": "Os Maias",
                    "returnedDate": "2027-01-09",
                    "daysDelayed": 3,
                    "fineValueInCents": 150
                  }
                }
                """.formatted(returnedId, returnedId, reader.getReaderNumber());
        lendingNotificationEventConsumer.onLendingEventMessage(lendingReturnedJson);

        UUID overdueId = UUID.randomUUID();
        String lendingOverdueJson = """
                {
                  "eventId": "%s",
                  "eventType": "LendingOverdue",
                  "eventVersion": 1,
                  "occurredAt": "2027-01-08T08:00:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "payload": {
                    "lendingNumber": "2026/15",
                    "readerNumber": "%s",
                    "bookTitle": "Os Maias",
                    "limitDate": "2027-01-06",
                    "daysOverdue": 2,
                    "fineValueInCents": 100
                  }
                }
                """.formatted(overdueId, overdueId, reader.getReaderNumber());
        lendingNotificationEventConsumer.onLendingEventMessage(lendingOverdueJson);

        assertEquals(3, emailSender.getSentCount());
        assertEquals(3, smsSender.getSentCount());
        assertEquals(3, webhookSender.getSentCount());
    }

    @Test
    void domainEventConsumersSyncUserIdentityAndSupportRf1AndRf3WithCompensation() {
        ReaderDetails reader = readerRepository.save(new ReaderDetails(
                7, "joao@mail.com", "João Antigo", "1995-06-02", "929292929",
                true, false, false, null, List.of("Sci-Fi", "História")));

        // 1. UserUpdated syncs replicated fullName locally
        UUID userUpdId = UUID.randomUUID();
        String userUpdatedJson = """
                {
                  "eventId": "%s",
                  "eventType": "UserUpdated",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:10:00Z",
                  "producer": "lms-authnusers",
                  "correlationId": "%s",
                  "payload": {
                    "username": "joao@mail.com",
                    "fullName": "João Atualizado",
                    "enabled": true
                  }
                }
                """.formatted(userUpdId, userUpdId);
        readerDomainEventsConsumer.onUserEventMessage(userUpdatedJson);
        assertEquals("João Atualizado", readerRepository.findByUsername("joao@mail.com").orElseThrow().getFullName());

        // 2. RF1 GenreConsolidationRequested + compensation
        UUID rf1SagaId = UUID.randomUUID();
        UUID rf1ReqEventId = UUID.randomUUID();
        String rf1Req = """
                {
                  "eventId": "%s",
                  "eventType": "GenreConsolidationRequested",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:15:00Z",
                  "producer": "lms-books",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "sourceGenre": "Sci-Fi",
                    "targetGenre": "Ficção Científica"
                  }
                }
                """.formatted(rf1ReqEventId, rf1SagaId, rf1SagaId);
        readerDomainEventsConsumer.onGenreEventMessage(rf1Req);

        ReaderDetails afterRf1 = readerRepository.findByUsername("joao@mail.com").orElseThrow();
        assertTrue(afterRf1.hasInterest("Ficção Científica"));
        assertFalse(afterRf1.hasInterest("Sci-Fi"));
        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("GenreConsolidationReadersUpdated").size());

        UUID rf1CancelEventId = UUID.randomUUID();
        String rf1Cancel = """
                {
                  "eventId": "%s",
                  "eventType": "GenreConsolidationCancelled",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:16:00Z",
                  "producer": "lms-books",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "sourceGenre": "Sci-Fi",
                    "targetGenre": "Ficção Científica",
                    "reason": "TIMEOUT"
                  }
                }
                """.formatted(rf1CancelEventId, rf1SagaId, rf1SagaId);
        readerDomainEventsConsumer.onGenreEventMessage(rf1Cancel);

        ReaderDetails afterRf1Cancel = readerRepository.findByUsername("joao@mail.com").orElseThrow();
        assertTrue(afterRf1Cancel.hasInterest("Sci-Fi"));
        assertFalse(afterRf1Cancel.hasInterest("Ficção Científica"));

        // 3. RF3 BookCopyLossReported + compensation
        UUID rf3SagaId = UUID.randomUUID();
        UUID rf3ReqEventId = UUID.randomUUID();
        String rf3Req = """
                {
                  "eventId": "%s",
                  "eventType": "BookCopyLossReported",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:20:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "lendingNumber": "2026/99",
                    "isbn": "9789720706386",
                    "copyId": "COPY-1",
                    "readerNumber": "%s"
                  }
                }
                """.formatted(rf3ReqEventId, rf3SagaId, rf3SagaId, reader.getReaderNumber());
        readerDomainEventsConsumer.onSagaEventMessage(rf3Req);

        ReaderDetails afterRf3 = readerRepository.findByUsername("joao@mail.com").orElseThrow();
        assertTrue(afterRf3.isBlockedForLending());
        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderBlocked").size());

        UUID rf3CancelEventId = UUID.randomUUID();
        String rf3Cancel = """
                {
                  "eventId": "%s",
                  "eventType": "BookCopyLossCancelled",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:21:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "readerNumber": "%s",
                    "reason": "BOOK_MARK_LOST_FAILED"
                  }
                }
                """.formatted(rf3CancelEventId, rf3SagaId, rf3SagaId, reader.getReaderNumber());
        readerDomainEventsConsumer.onSagaEventMessage(rf3Cancel);

        ReaderDetails afterRf3Cancel = readerRepository.findByUsername("joao@mail.com").orElseThrow();
        assertFalse(afterRf3Cancel.isBlockedForLending());
    }
}
