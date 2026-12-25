package pt.psoft.g1.psoftg1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxRelay;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxStatus;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;
import pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging.UserSagaEventConsumer;
import pt.psoft.g1.psoftg1.usermanagement.model.Reader;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthnUsersEvolutionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private OutboxRelay outboxRelay;

    @Autowired
    private UserSagaEventConsumer userSagaEventConsumer;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setup() {
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
    }

    @Test
    void actuatorHealthAndInfoAreAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk());
    }

    @Test
    void rf2SagaDisablesAccountPreservingHistoryBlocksLoginAndCompensatesConditionally() throws Exception {
        String username = "rf2.reader." + UUID.randomUUID().toString().substring(0, 6) + "@mail.com";
        Reader user = Reader.newReader(username, "StrongPass1!", "Ana Historical");
        userRepository.save(user);

        // 1. Login succeeds before deactivation
        mockMvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StrongPass1!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Authorization"));

        // 2. Receive ReaderLoansVerified (with extra unknown property for Tolerant Reader)
        UUID sagaId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        String verifiedJson = """
                {
                  "eventId": "%s",
                  "eventType": "ReaderLoansVerified",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:30:00Z",
                  "producer": "lms-lendings",
                  "correlationId": "%s",
                  "extraUnknownField": "tolerated",
                  "payload": {
                    "sagaId": "%s",
                    "readerNumber": "2026/4",
                    "username": "%s",
                    "activeLoansCount": 0
                  }
                }
                """.formatted(eventId, sagaId, sagaId, username);

        userSagaEventConsumer.onSagaEventMessage(verifiedJson);

        // Duplicate delivery with same eventId must be ignored (idempotency)
        userSagaEventConsumer.onSagaEventMessage(verifiedJson);

        User disabledUser = userRepository.findByUsername(username).orElseThrow();
        assertFalse(disabledUser.isEnabled());
        assertEquals(username, disabledUser.getUsername());

        List<OutboxEvent> disabledEvents = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("UserAccountDisabled");
        assertEquals(1, disabledEvents.size());
        assertEquals(OutboxStatus.PENDING, disabledEvents.get(0).getStatus());

        // 3. Login must now fail cleanly with 401 Unauthorized
        mockMvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StrongPass1!\"}"))
                .andExpect(status().isUnauthorized());

        // 4. OutboxRelay publishes pending events using FOR UPDATE SKIP LOCKED
        int published = outboxRelay.relayPendingEvents();
        assertTrue(published >= 1);
        assertEquals(OutboxStatus.PUBLISHED,
                outboxEventRepository.findById(disabledEvents.get(0).getId()).orElseThrow().getStatus());
        verify(rabbitTemplate, atLeastOnce()).send(any(), any(), any(Message.class), any(CorrelationData.class));

        // 5. Compensation with wrong sagaId must NOT reactivate
        UUID wrongSagaId = UUID.randomUUID();
        UUID wrongCancelId = UUID.randomUUID();
        String wrongCancelJson = """
                {
                  "eventId": "%s",
                  "eventType": "ReaderClosureCancelled",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:31:00Z",
                  "producer": "lms-readers",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "readerNumber": "2026/4",
                    "username": "%s",
                    "reason": "UNRELATED_SAGA"
                  }
                }
                """.formatted(wrongCancelId, wrongSagaId, wrongSagaId, username);
        userSagaEventConsumer.onSagaEventMessage(wrongCancelJson);
        assertFalse(userRepository.findByUsername(username).orElseThrow().isEnabled());

        // 6. Compensation with owning sagaId reactivates and restores login
        UUID cancelEventId = UUID.randomUUID();
        String cancelJson = """
                {
                  "eventId": "%s",
                  "eventType": "ReaderClosureCancelled",
                  "eventVersion": 1,
                  "occurredAt": "2026-12-23T08:32:00Z",
                  "producer": "lms-readers",
                  "correlationId": "%s",
                  "payload": {
                    "sagaId": "%s",
                    "readerNumber": "2026/4",
                    "username": "%s",
                    "reason": "SAGA_TIMEOUT"
                  }
                }
                """.formatted(cancelEventId, sagaId, sagaId, username);
        userSagaEventConsumer.onSagaEventMessage(cancelJson);

        assertTrue(userRepository.findByUsername(username).orElseThrow().isEnabled());
        mockMvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StrongPass1!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Authorization"));

        // 7. Outbox contains UserUpdated events emitted during deactivation & reactivation
        List<OutboxEvent> userUpdatedEvents = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("UserUpdated");
        assertTrue(userUpdatedEvents.size() >= 2);
    }
}
