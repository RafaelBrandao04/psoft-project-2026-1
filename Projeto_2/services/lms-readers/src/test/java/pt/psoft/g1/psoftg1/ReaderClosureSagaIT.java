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
import org.springframework.test.web.servlet.MvcResult;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSagaStatus;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderMembershipStatus;
import pt.psoft.g1.psoftg1.readermanagement.repositories.GenreConsolidationAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReaderClosureSagaIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private ReaderClosureSagaRepository sagaRepository;

    @Autowired
    private ReaderClosureSagaService sagaService;

    @Autowired
    private ReaderDomainEventsConsumer eventsConsumer;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private GenreConsolidationAuditRepository auditRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @MockBean
    private ReaderAccountClient accountClient;

    @Value("${jwt.public.key}")
    private RSAPublicKey rsaPublicKey;

    @Value("classpath:rsa.private.key")
    private RSAPrivateKey rsaPrivateKey;

    private String librarianToken;
    private String readerToken;
    private int currentYear;

    @BeforeEach
    void cleanState() {
        sagaRepository.deleteAll();
        auditRepository.deleteAll();
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
        readerRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM reader_number_sequences");
        librarianToken = generateJwt("1,librarian@mail.com", "LIBRARIAN");
        readerToken = generateJwt("4,reader4@mail.com", "READER");
        currentYear = LocalDate.now().getYear();
    }

    private ReaderDetails saveActiveReader(int seq, String email) {
        return readerRepository.save(new ReaderDetails(
                seq, email, "Ana Silva", "1998-05-10", "912345678",
                true, true, false, null, List.of("Romance"), 12));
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

    private UUID startClosureViaApi(int seq) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, seq)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Retry-After", "2"))
                .andExpect(header().string("Location", containsString("/api/readers/closure-requests/")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.readerNumber").value(currentYear + "/" + seq))
                .andExpect(jsonPath("$.loansVerified").value(false))
                .andExpect(jsonPath("$.accountDisabled").value(false))
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("sagaId").asText());
    }

    private String eventJson(UUID eventId, String eventType, UUID sagaId, String readerNumber, String username,
            String extraJson) {
        return String.format(
                "{\"eventId\":\"%s\",\"eventType\":\"%s\",\"eventVersion\":1,"
                        + "\"occurredAt\":\"2026-12-28T12:00:00Z\",\"producer\":\"test\",\"correlationId\":\"%s\","
                        + "\"payload\":{\"sagaId\":\"%s\",\"readerNumber\":\"%s\",\"username\":\"%s\"%s}}",
                eventId, eventType, sagaId, sagaId, readerNumber, username, extraJson);
    }

    /** The last ReaderUpdated is what lms-lendings copies: it must say that the reader may borrow again. */
    private void assertReaderPublishedAsActive(ReaderDetails reader, int expectedEvents) throws Exception {
        List<OutboxEvent> updated = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderUpdated");
        assertEquals(expectedEvents, updated.size());
        OutboxEvent last = updated.get(updated.size() - 1);
        assertEquals("readers.reader.updated", last.getRoutingKey());
        JsonNode payload = objectMapper.readTree(last.getPayload()).path("payload");
        assertEquals(reader.getReaderNumber(), payload.path("readerNumber").asText());
        assertEquals(reader.getUsername(), payload.path("username").asText());
        assertEquals("ACTIVE", payload.path("membershipStatus").asText());
        assertFalse(payload.path("blockedForLending").asBoolean(true));
    }

    @Test
    void happyPathOrderA_loansVerifiedThenAccountDisabled() throws Exception {
        ReaderDetails reader = saveActiveReader(4, "reader4@mail.com");
        UUID sagaId = startClosureViaApi(4);

        ReaderDetails pendingReader = readerRepository.findById(reader.getId()).orElseThrow();
        assertEquals(ReaderMembershipStatus.PENDING_CLOSURE, pendingReader.getMembershipStatus());

        List<OutboxEvent> requested = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureRequested");
        assertEquals(1, requested.size());
        assertEquals("readers.reader.closure.requested", requested.get(0).getRoutingKey());
        JsonNode requestedPayload = objectMapper.readTree(requested.get(0).getPayload()).path("payload");
        assertEquals(sagaId.toString(), requestedPayload.path("sagaId").asText());
        assertEquals(reader.getReaderNumber(), requestedPayload.path("readerNumber").asText());
        assertEquals(reader.getUsername(), requestedPayload.path("username").asText());

        // Step 1: lms-lendings confirms zero active loans
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));

        ReaderClosureSaga afterLoans = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.PENDING, afterLoans.getStatus());
        assertTrue(afterLoans.isLoansVerified());
        assertFalse(afterLoans.isAccountDisabled());
        assertEquals(ReaderMembershipStatus.PENDING_CLOSURE,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());

        // Step 2: lms-authnusers confirms account disabled -> fan-in complete
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "UserAccountDisabled", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":true"));

        ReaderClosureSaga completed = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.COMPLETED, completed.getStatus());
        assertEquals(ReaderMembershipStatus.CLOSED,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());

        List<OutboxEvent> closedEvents = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderMembershipClosed");
        assertEquals(1, closedEvents.size());
        assertEquals("readers.reader.membership.closed", closedEvents.get(0).getRoutingKey());
        JsonNode closedPayload = objectMapper.readTree(closedEvents.get(0).getPayload()).path("payload");
        assertEquals(sagaId.toString(), closedPayload.path("sagaId").asText());
        assertEquals(reader.getReaderNumber(), closedPayload.path("readerNumber").asText());
        assertEquals(reader.getUsername(), closedPayload.path("username").asText());
        assertEquals("CLOSED", closedPayload.path("membershipStatus").asText());

        mockMvc.perform(get("/api/readers/closure-requests/{sagaId}", sagaId)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.loansVerified").value(true))
                .andExpect(jsonPath("$.accountDisabled").value(true));
    }

    @Test
    void happyPathOrderB_accountDisabledArrivesBeforeLoansVerified() throws Exception {
        ReaderDetails reader = saveActiveReader(5, "reader5@mail.com");
        UUID sagaId = startClosureViaApi(5);

        // Reversed fan-in order: lms-authnusers replies first
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "UserAccountDisabled", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":true"));

        ReaderClosureSaga afterUsers = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.PENDING, afterUsers.getStatus());
        assertFalse(afterUsers.isLoansVerified());
        assertTrue(afterUsers.isAccountDisabled());
        assertEquals(ReaderMembershipStatus.PENDING_CLOSURE,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());

        // Then lms-lendings reply arrives -> completes fan-in
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));

        assertEquals(ReaderClosureSagaStatus.COMPLETED, sagaRepository.findById(sagaId).orElseThrow().getStatus());
        assertEquals(ReaderMembershipStatus.CLOSED,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());
        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderMembershipClosed").size());
    }

    @Test
    void rejectsClosureWhenReaderHasActiveLoansWithoutPublishingCancellation() throws Exception {
        ReaderDetails reader = saveActiveReader(6, "reader6@mail.com");
        UUID sagaId = startClosureViaApi(6);

        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderHasActiveLoans", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":2,\"reason\":\"Reader still has active loans\""));

        ReaderClosureSaga rejected = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.REJECTED, rejected.getStatus());
        assertEquals("Reader still has active loans", rejected.getFailureReason());
        assertEquals(ReaderMembershipStatus.ACTIVE,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());
        assertReaderPublishedAsActive(reader, 1);
        // Saga Rule #5: neither lms-lendings nor lms-authnusers changed state
        assertTrue(outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureCancelled").isEmpty());
    }

    @Test
    void compensatesWhenUserAccountDisableFails() throws Exception {
        ReaderDetails reader = saveActiveReader(7, "reader7@mail.com");
        UUID sagaId = startClosureViaApi(7);

        // Realistic sequence: lms-lendings verified first (still PENDING), then lms-authnusers fails
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));
        ReaderClosureSaga afterLoans = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.PENDING, afterLoans.getStatus());
        assertTrue(afterLoans.isLoansVerified());

        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "UserAccountDisableFailed", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":false,\"errorReason\":\"User not found\""));

        ReaderClosureSaga failed = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.FAILED, failed.getStatus());
        assertEquals("User not found", failed.getFailureReason());
        assertEquals(ReaderMembershipStatus.ACTIVE,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());

        List<OutboxEvent> cancelled = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureCancelled");
        assertEquals(1, cancelled.size());
        assertEquals("readers.reader.closure.cancelled", cancelled.get(0).getRoutingKey());
        JsonNode cancelledPayload = objectMapper.readTree(cancelled.get(0).getPayload()).path("payload");
        assertEquals(sagaId.toString(), cancelledPayload.path("sagaId").asText());
        assertEquals(reader.getReaderNumber(), cancelledPayload.path("readerNumber").asText());
        assertEquals(reader.getUsername(), cancelledPayload.path("username").asText());
        assertEquals("User not found", cancelledPayload.path("reason").asText());
        assertReaderPublishedAsActive(reader, 1);

        // Late ReaderLoansVerified after FAILED re-emits cancellation (Saga Rule #10)
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));
        assertEquals(2, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureCancelled").size());
    }

    @Test
    void cancelsOverdueSagaOnTimeoutAndReEmitsCancellationOnLateConfirmations() throws Exception {
        ReaderDetails reader = saveActiveReader(8, "reader8@mail.com");
        UUID sagaId = startClosureViaApi(8);
        ReaderClosureSaga saga = sagaRepository.findById(sagaId).orElseThrow();

        // Exact deadline boundary matches ReaderClosureSaga.isOverdue (strictly after deadline)
        assertEquals(0, sagaService.cancelOverdue(saga.getDeadline().minusSeconds(1)));
        assertEquals(0, sagaService.cancelOverdue(saga.getDeadline()));
        assertEquals(1, sagaService.cancelOverdue(saga.getDeadline().plusMillis(1)));

        ReaderClosureSaga cancelledSaga = sagaRepository.findById(sagaId).orElseThrow();
        assertEquals(ReaderClosureSagaStatus.CANCELLED, cancelledSaga.getStatus());
        assertEquals("SAGA_TIMEOUT", cancelledSaga.getFailureReason());
        assertEquals(ReaderMembershipStatus.ACTIVE,
                readerRepository.findById(reader.getId()).orElseThrow().getMembershipStatus());
        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureCancelled").size());

        assertReaderPublishedAsActive(reader, 1);

        // Late confirmations arrive after timeout -> cancellation is re-sent idempotently (Saga Rule #10)
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "UserAccountDisabled", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":true"));

        assertEquals(3, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderClosureCancelled").size());
    }

    @Test
    void cancellationAfterANameChangePublishesTheReaderAsActiveAgain() throws Exception {
        ReaderDetails reader = saveActiveReader(10, "reader10@mail.com");
        UUID sagaId = startClosureViaApi(10);

        // UserUpdated is applied while the Saga is open: the event published then says PENDING_CLOSURE
        eventsConsumer.onUserEventMessage(String.format(
                "{\"eventId\":\"%s\",\"eventType\":\"UserUpdated\",\"eventVersion\":1,\"occurredAt\":\"%s\","
                        + "\"payload\":{\"username\":\"reader10@mail.com\",\"previousUsername\":\"reader10@mail.com\","
                        + "\"fullName\":\"Ana Maria Silva\"}}",
                UUID.randomUUID(), Instant.now()));
        List<OutboxEvent> duringSaga = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderUpdated");
        assertEquals(1, duringSaga.size());
        assertEquals("PENDING_CLOSURE", objectMapper.readTree(duringSaga.get(0).getPayload())
                .path("payload").path("membershipStatus").asText());

        Instant deadline = sagaRepository.findById(sagaId).orElseThrow().getDeadline();
        assertEquals(1, sagaService.cancelOverdue(deadline.plusMillis(1)));

        assertReaderPublishedAsActive(reader, 2);
    }

    @Test
    void ignoresDuplicateEventDeliveriesIdempotently() throws Exception {
        ReaderDetails reader = saveActiveReader(9, "reader9@mail.com");
        UUID sagaId = startClosureViaApi(9);

        UUID loansEventId = UUID.randomUUID();
        String loansMsg = eventJson(
                loansEventId, "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0");
        eventsConsumer.onSagaEventMessage(loansMsg);
        eventsConsumer.onSagaEventMessage(loansMsg);

        UUID userEventId = UUID.randomUUID();
        String userMsg = eventJson(
                userEventId, "UserAccountDisabled", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":true");
        eventsConsumer.onSagaEventMessage(userMsg);
        eventsConsumer.onSagaEventMessage(userMsg);

        assertEquals(ReaderClosureSagaStatus.COMPLETED, sagaRepository.findById(sagaId).orElseThrow().getStatus());
        assertEquals(1, outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderMembershipClosed").size());
        assertTrue(outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("ReaderUpdated").isEmpty());
    }

    @Test
    void refusesInvalidAndUnauthorizedRequestsAndBlocksPatchWhilePendingClosure() throws Exception {
        ReaderDetails reader = saveActiveReader(4, "reader4@mail.com");
        UUID randomSagaId = UUID.randomUUID();

        // 401 without token (POST and GET)
        mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, 4))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/readers/closure-requests/{sagaId}", randomSagaId))
                .andExpect(status().isUnauthorized());

        // 403 for READER role (POST and GET)
        mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, 4)
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/readers/closure-requests/{sagaId}", randomSagaId)
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isForbidden());

        // 404 unknown reader
        mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, 999)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isNotFound());

        // 404 unknown saga
        mockMvc.perform(get("/api/readers/closure-requests/{sagaId}", randomSagaId)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isNotFound());

        // Start valid closure
        UUID sagaId = startClosureViaApi(4);

        // 409 duplicate pending closure
        mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, 4)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isConflict());

        // 409 PATCH while PENDING_CLOSURE
        mockMvc.perform(multipart("/api/readers")
                        .with(req -> {
                            req.setMethod("PATCH");
                            return req;
                        })
                        .header("Authorization", "Bearer " + readerToken)
                        .header("If-Match", String.valueOf(readerRepository.findById(reader.getId()).orElseThrow().getVersion()))
                        .param("fullName", "Changed Mid Saga"))
                .andExpect(status().isConflict());

        // Complete closure -> 409 for already closed reader
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "ReaderLoansVerified", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"activeLoansCount\":0"));
        eventsConsumer.onSagaEventMessage(eventJson(
                UUID.randomUUID(), "UserAccountDisabled", sagaId, reader.getReaderNumber(), reader.getUsername(),
                ",\"disabled\":true"));

        mockMvc.perform(post("/api/readers/{year}/{seq}/closure-requests", currentYear, 4)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isConflict());
    }
}
