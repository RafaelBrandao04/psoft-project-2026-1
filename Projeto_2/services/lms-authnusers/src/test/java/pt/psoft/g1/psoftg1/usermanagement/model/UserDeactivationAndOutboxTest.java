package pt.psoft.g1.psoftg1.usermanagement.model;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxRelay;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserDeactivationAndOutboxTest {

    @Test
    void disableForSagaPreservesUsernameAndOnlyOwningSagaCanReactivate() {
        User user = Reader.newReader("reader@mail.com", "SecurePass1!", "Ana Reader");
        UUID sagaA = UUID.randomUUID();
        UUID sagaB = UUID.randomUUID();

        assertTrue(user.isEnabled());
        assertTrue(user.disableForSaga(sagaA));
        assertFalse(user.isEnabled());
        assertEquals("reader@mail.com", user.getUsername());
        assertEquals(sagaA, user.getDisabledBySagaId());

        // Second disable is idempotent no-op
        assertFalse(user.disableForSaga(sagaA));

        // Different saga cannot reactivate (Saga Rule #5)
        assertFalse(user.reactivateIfDisabledBySaga(sagaB));
        assertFalse(user.isEnabled());

        // Owning saga reactivates cleanly
        assertTrue(user.reactivateIfDisabledBySaga(sagaA));
        assertTrue(user.isEnabled());
        assertNull(user.getDisabledBySagaId());
    }

    @Test
    void outboxRelayEscalatesToFailedAfterMaxRetries() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitmqProperties props = new RabbitmqProperties();
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        OutboxEvent event = new OutboxEvent(
                UUID.randomUUID(), "User", "reader@mail.com", "UserAccountDisabled", 1,
                "users.account.disabled", UUID.randomUUID(), "{}", Instant.now().minusSeconds(1));
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));
        doThrow(new RuntimeException("Broker down"))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, props, registry, true, 10, 2, 1);
        relay.relayPendingEvents();
        assertEquals(OutboxStatus.PENDING, event.getStatus());

        relay.relayPendingEvents();
        assertEquals(OutboxStatus.FAILED, event.getStatus());
        assertEquals(1.0, registry.counter("outbox_events_failed_total").count());
    }
}
