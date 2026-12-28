package pt.psoft.g1.psoftg1.shared.outbox;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.connection.CorrelationData.Confirm;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.net.ConnectException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** How much of a backlog one run of the relay publishes, and which failures use an attempt of the event. */
class OutboxRelayTest {

    private static final int BATCH = 3;

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final OutboxRelay relay = new OutboxRelay(repository, rabbitTemplate, new RabbitmqProperties(), null, true,
            BATCH, 5, 2);

    @Test
    void aBacklogIsPublishedInOneRunUntilABatchIsNotFull() {
        List<OutboxEvent> last = events(1);
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenReturn(events(BATCH), events(BATCH), last);

        relay.scheduledRelay();

        verify(repository, times(3)).findReadyForPublishLocked(any(), anyInt());
        verify(rabbitTemplate, times(2 * BATCH + 1)).send(any(), any(), any(Message.class), any(CorrelationData.class));
        assertThat(last.get(0).getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
    }

    @Test
    void oneRunIsLimitedSoTheOtherScheduledTasksAlsoRun() {
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenAnswer(call -> events(BATCH));

        relay.scheduledRelay();

        verify(repository, times(OutboxRelay.MAX_BATCHES_PER_RUN)).findReadyForPublishLocked(any(), anyInt());
    }

    @Test
    void anUnreachableBrokerEndsTheRunAndTheEventsStayPending() {
        List<OutboxEvent> pending = events(BATCH);
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenReturn(pending);
        doThrow(new AmqpConnectException(new ConnectException("broker down")))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        relay.scheduledRelay();
        relay.scheduledRelay();

        verify(repository, times(1)).findReadyForPublishLocked(any(), anyInt());
        assertThat(pending).allMatch(event -> event.getStatus() == OutboxStatus.PENDING && event.getRetryCount() == 0);
    }

    @Test
    void theBatchIsSentBeforeTheFirstConfirmIsAwaited() {
        List<OutboxEvent> pending = events(BATCH);
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenReturn(pending, List.of());
        List<CorrelationData> sent = new ArrayList<>();
        doAnswer(call -> {
            sent.add(call.getArgument(3));
            if (sent.size() == BATCH) {
                // the broker answers only after the last message: awaiting one by one would time out on the first
                sent.forEach(correlation -> correlation.getFuture().complete(new Confirm(true, null)));
            }
            return null;
        }).when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        relayAwaitingConfirms().scheduledRelay();

        assertThat(pending).allMatch(event -> event.getStatus() == OutboxStatus.PUBLISHED);
    }

    @Test
    void onlyTheEventTheBrokerRefusesUsesAnAttempt() {
        List<OutboxEvent> pending = events(BATCH);
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenReturn(pending, List.of());
        confirms(new Confirm(true, null), new Confirm(false, null), new Confirm(true, null));

        relayAwaitingConfirms().scheduledRelay();

        assertThat(pending).extracting(OutboxEvent::getStatus)
                .containsExactly(OutboxStatus.PUBLISHED, OutboxStatus.PENDING, OutboxStatus.PUBLISHED);
        assertThat(pending).extracting(OutboxEvent::getRetryCount).containsExactly(0, 1, 0);
    }

    @Test
    void aChannelClosedHalfWayUsesNoAttempt() {
        List<OutboxEvent> pending = events(BATCH);
        when(repository.findReadyForPublishLocked(any(), anyInt())).thenReturn(pending, List.of());
        Confirm closed = new Confirm(false, "channel closed");
        confirms(new Confirm(true, null), closed, closed);

        relayAwaitingConfirms().scheduledRelay();

        assertThat(pending).extracting(OutboxEvent::getStatus)
                .containsExactly(OutboxStatus.PUBLISHED, OutboxStatus.PENDING, OutboxStatus.PENDING);
        assertThat(pending).allMatch(event -> event.getRetryCount() == 0);
    }

    private OutboxRelay relayAwaitingConfirms() {
        return new OutboxRelay(repository, rabbitTemplate, new RabbitmqProperties(), null, true, BATCH, 5, 2, 200);
    }

    private void confirms(Confirm... confirms) {
        Iterator<Confirm> next = List.of(confirms).iterator();
        doAnswer(call -> call.<CorrelationData>getArgument(3).getFuture().complete(next.next()))
                .when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));
    }

    private static List<OutboxEvent> events(int count) {
        return Stream.generate(OutboxRelayTest::event).limit(count).toList();
    }

    private static OutboxEvent event() {
        return new OutboxEvent(UUID.randomUUID(), "Book", "9789720049576", "BOOK_UPDATED", 1, "books.book.updated", null,
                "{}", null);
    }
}
