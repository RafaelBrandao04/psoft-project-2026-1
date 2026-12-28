package pt.psoft.g1.psoftg1.shared.outbox;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.net.ConnectException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayTest {

    private OutboxEvent samplePendingEvent() {
        return new OutboxEvent(
                UUID.randomUUID(),
                "Reader",
                "2026/1",
                "ReaderRegistered",
                1,
                "readers.reader.registered",
                UUID.randomUUID(),
                "{\"eventType\":\"ReaderRegistered\"}",
                Instant.now().minusSeconds(1));
    }

    @Test
    void publishesPendingEventAndMarksPublishedWithMetric() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitmqProperties props = new RabbitmqProperties();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        OutboxEvent event = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));

        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, props, meterRegistry, true, 10, 3, 2);
        int published = relay.relayPendingEvents();

        assertEquals(1, published);
        assertEquals(OutboxStatus.PUBLISHED, event.getStatus());
        assertNotNull(event.getPublishedAt());
        verify(rabbitTemplate).send(eq("lms.events"), eq("readers.reader.registered"), any(Message.class), any(CorrelationData.class));
        assertEquals(1.0, meterRegistry.counter("outbox_events_published_total").count());
    }

    @Test
    void appliesBoundedExponentialBackoffAndEscalatesToFailedAfterMaxRetries() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitmqProperties props = new RabbitmqProperties();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        OutboxEvent event = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));
        doThrow(new RuntimeException("RabbitMQ connection refused"))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, props, meterRegistry, true, 10, 3, 2);

        // Attempt 1 -> PENDING with backoff
        assertEquals(0, relay.relayPendingEvents());
        assertEquals(OutboxStatus.PENDING, event.getStatus());
        assertEquals(1, event.getRetryCount());
        assertTrue(event.getNextAttemptAt().isAfter(Instant.now()));

        // Attempt 2 -> PENDING with increased backoff
        assertEquals(0, relay.relayPendingEvents());
        assertEquals(OutboxStatus.PENDING, event.getStatus());
        assertEquals(2, event.getRetryCount());

        // Attempt 3 -> reaches maxRetries=3 -> escalates to FAILED + increments metric
        assertEquals(0, relay.relayPendingEvents());
        assertEquals(OutboxStatus.FAILED, event.getStatus());
        assertEquals(3, event.getRetryCount());
        assertEquals(1.0, meterRegistry.counter("outbox_events_failed_total").count());
    }

    @Test
    void publisherConfirmNackTriggersRetryAndDoesNotMarkPublished() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitmqProperties props = new RabbitmqProperties();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        OutboxEvent event = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));
        doAnswer(inv -> {
            CorrelationData cd = inv.getArgument(3);
            cd.getFuture().complete(new CorrelationData.Confirm(false, null));
            return null;
        }).when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, props, meterRegistry, true, 10, 3, 2, 1000L);
        int published = relay.relayPendingEvents();

        assertEquals(0, published);
        assertEquals(OutboxStatus.PENDING, event.getStatus());
        assertEquals(1, event.getRetryCount());
        assertTrue(event.getLastError().contains("NACK"));
    }

    @Test
    void brokerOutageConsumesNoAttemptsAndStopsTheBatch() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        OutboxEvent first = samplePendingEvent();
        OutboxEvent second = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(first, second));
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));
        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, new RabbitmqProperties(), new SimpleMeterRegistry(),
                true, 10, 3, 2);

        for (int attempt = 0; attempt < 10; attempt++) {
            assertEquals(0, relay.relayPendingEvents());
        }

        assertEquals(OutboxStatus.PENDING, first.getStatus());
        assertEquals(0, first.getRetryCount());
        assertEquals(0, second.getRetryCount());
        verify(rabbitTemplate, times(10)).send(any(), any(), any(Message.class), any(CorrelationData.class));

        // While the backoff lasts, the scheduled relay does not even query the outbox
        relay.scheduledRelay();
        verify(repo, times(10)).findReadyForPublishLocked(any(Instant.class), anyInt());
    }

    @Test
    void missingPublisherConfirmIsTreatedAsBrokerOutage() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        OutboxEvent event = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));
        OutboxRelay relay = new OutboxRelay(repo, mock(RabbitTemplate.class), new RabbitmqProperties(),
                new SimpleMeterRegistry(), true, 10, 3, 2, 20L);

        assertEquals(0, relay.relayPendingEvents());
        assertEquals(OutboxStatus.PENDING, event.getStatus());
        assertEquals(0, event.getRetryCount());
    }

    @Test
    void connectionLostBeforeTheConfirmConsumesNoAttempt() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        OutboxEvent event = samplePendingEvent();
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt())).thenReturn(List.of(event));
        doAnswer(call -> call.<CorrelationData>getArgument(3).getFuture()
                .complete(new CorrelationData.Confirm(false, "channel closed")))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));
        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, new RabbitmqProperties(), new SimpleMeterRegistry(),
                true, 10, 3, 2, 1000L);

        assertEquals(0, relay.relayPendingEvents());
        assertEquals(OutboxStatus.PENDING, event.getStatus());
        assertEquals(0, event.getRetryCount());
    }

    @Test
    void theBatchIsSentBeforeTheFirstConfirmIsAwaited() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt()))
                .thenReturn(List.of(samplePendingEvent(), samplePendingEvent()));
        List<CorrelationData> sent = new ArrayList<>();
        doAnswer(call -> {
            sent.add(call.getArgument(3));
            if (sent.size() == 2) {
                sent.forEach(correlation -> correlation.getFuture().complete(new CorrelationData.Confirm(true, null)));
            }
            return null;
        }).when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));
        OutboxRelay relay = new OutboxRelay(repo, rabbitTemplate, new RabbitmqProperties(), new SimpleMeterRegistry(),
                true, 10, 3, 2, 200L);

        assertEquals(2, relay.relayPendingEvents());
    }

    @Test
    void oneRunPublishesFullBatchesUpToALimit() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        when(repo.findReadyForPublishLocked(any(Instant.class), anyInt()))
                .thenAnswer(call -> List.of(samplePendingEvent()))
                .thenAnswer(call -> List.of(samplePendingEvent()))
                .thenReturn(List.of());
        new OutboxRelay(repo, mock(RabbitTemplate.class), new RabbitmqProperties(), new SimpleMeterRegistry(),
                true, 1, 3, 2).scheduledRelay();
        verify(repo, times(3)).findReadyForPublishLocked(any(Instant.class), anyInt());

        OutboxEventRepository endless = mock(OutboxEventRepository.class);
        when(endless.findReadyForPublishLocked(any(Instant.class), anyInt()))
                .thenAnswer(call -> List.of(samplePendingEvent()));
        new OutboxRelay(endless, mock(RabbitTemplate.class), new RabbitmqProperties(), new SimpleMeterRegistry(),
                true, 1, 3, 2).scheduledRelay();
        verify(endless, times(OutboxRelay.MAX_BATCHES_PER_RUN)).findReadyForPublishLocked(any(Instant.class), anyInt());
    }
}
