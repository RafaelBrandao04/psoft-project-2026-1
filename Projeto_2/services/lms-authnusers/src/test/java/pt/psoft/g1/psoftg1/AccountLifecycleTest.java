package pt.psoft.g1.psoftg1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;
import pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging.UserSagaEventConsumer;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Registration, login, self-service change of the account and rejected RF2 steps. */
@SpringBootTest
@AutoConfigureMockMvc
class AccountLifecycleTest {

    private static final String PASSWORD = "StrongPass1!";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private ProcessedEventRepository processedEventRepository;
    @Autowired
    private UserSagaEventConsumer consumer;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void cleanState() {
        processedEventRepository.deleteAll();
        outboxEventRepository.deleteAll();
    }

    @Test
    void registeredAccountCanLogIn() throws Exception {
        String username = newUsername();
        register(username).andExpect(status().isOk());
        login(username, PASSWORD).andExpect(status().isOk());
        register(username).andExpect(status().isConflict());
    }

    @Test
    void ownerChangesUsernamePasswordAndName() throws Exception {
        String username = newUsername();
        String renamed = newUsername();
        register(username);
        String token = tokenOf(username);

        changeAccount(token, "{\"username\":\"" + renamed + "\",\"password\":\"OtherPass2!\",\"name\":\"Ana Nova\"}")
                .andExpect(status().isOk());

        login(username, PASSWORD).andExpect(status().isUnauthorized());
        login(renamed, "OtherPass2!").andExpect(status().isOk());
        assertEquals("Ana Nova", userRepository.findByUsername(renamed).orElseThrow().getName().toString());
        List<OutboxEvent> events = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("UserUpdated");
        assertEquals(1, events.size());
        assertTrue(events.get(0).getPayload().contains("\"previousUsername\":\"" + username + "\""));
    }

    @Test
    void selfServiceRefusesAnonymousTakenInvalidAndDisabled() throws Exception {
        String username = newUsername();
        String taken = newUsername();
        register(username);
        register(taken);
        String token = tokenOf(username);

        mockMvc.perform(patch("/api/users/me").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        changeAccount(token, "{\"username\":\"" + taken + "\"}").andExpect(status().isConflict());
        changeAccount(token, "{\"password\":\"weak\"}").andExpect(status().isBadRequest());
        changeAccount(token, "{\"username\":\"not-an-email\"}").andExpect(status().isBadRequest());

        User user = userRepository.findByUsername(username).orElseThrow();
        user.setEnabled(false);
        userRepository.save(user);
        changeAccount(token, "{\"name\":\"Ana\"}").andExpect(status().isForbidden());
    }

    @Test
    void deactivationOfAnUnknownUserPublishesTheFailureEventOnce() {
        UUID sagaId = UUID.randomUUID();
        String json = """
                {"eventId":"%s","eventType":"ReaderLoansVerified","eventVersion":1,"correlationId":"%s",
                 "payload":{"sagaId":"%s","readerNumber":"2026/9","username":"ghost@mail.com"}}
                """.formatted(UUID.randomUUID(), sagaId, sagaId);

        consumer.onSagaEventMessage(json);
        consumer.onSagaEventMessage(json);

        List<OutboxEvent> failures = outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("UserAccountDisableFailed");
        assertEquals(1, failures.size());
        assertEquals(sagaId, failures.get(0).getCorrelationId());
        assertEquals(1, processedEventRepository.count());
        assertThrows(IllegalArgumentException.class, () -> consumer.onSagaEventMessage("not json"));
    }

    private static String newUsername() {
        return "user." + UUID.randomUUID().toString().substring(0, 8) + "@mail.com";
    }

    private ResultActions register(String username) throws Exception {
        return mockMvc.perform(post("/api/public/register").contentType(MediaType.APPLICATION_JSON).content(
                "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"name\":\"Ana Silva\",\"role\":\"READER\"}"));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/public/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private String tokenOf(String username) throws Exception {
        return login(username, PASSWORD).andReturn().getResponse().getHeader("Authorization");
    }

    private ResultActions changeAccount(String token, String json) throws Exception {
        return mockMvc.perform(patch("/api/users/me").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
