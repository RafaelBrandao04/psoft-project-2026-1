package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.notifications.CompositeNotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The messages the readers receive about their lendings (tests of P1's LendingNotificationListener). */
class LendingNotificationEventConsumerTest {

    private static final String LENDING = "\"lendingNumber\":\"2026/10\",\"readerNumber\":\"2026/1\","
            + "\"isbn\":\"9780201485677\",\"bookTitle\":\"Refactoring\",";
    private static final String CREATED = LENDING + "\"startDate\":\"2026-11-01\",\"limitDate\":\"2026-11-15\"";

    private final NotificationSender sender = mock(NotificationSender.class);
    private final ReaderRepository readerRepository = mock(ReaderRepository.class);
    private final ReaderLendingService lendingService = mock(ReaderLendingService.class);

    @BeforeEach
    void setUp() {
        when(readerRepository.findByReaderNumber("2026/1")).thenReturn(Optional.of(new ReaderDetails(1,
                "reader@example.com", "Alice Smith", "1995-05-20", "912345678", true, false, false, null,
                List.of(), 12)));
    }

    @Test
    void aNewLendingIsConfirmedToTheReader() {
        receive(sender, "LendingCreated", CREATED);

        NotificationRequest request = sent();
        assertThat(request.readerNumber()).isEqualTo("2026/1");
        assertThat(request.recipientEmail()).isEqualTo("reader@example.com");
        assertThat(request.recipientPhoneNumber()).isEqualTo("912345678");
        assertThat(request.recipientName()).isEqualTo("Alice Smith");
        assertThat(request.eventType()).isEqualTo("LENDING_CREATED");
        assertThat(request.subject()).contains("Refactoring");
        assertThat(request.body()).contains("2026/10", "9780201485677", "2026-11-15");
    }

    @Test
    void anUnknownReaderGetsTheDefaultName() {
        when(readerRepository.findByReaderNumber("2026/1")).thenReturn(Optional.empty());

        receive(sender, "LendingCreated", CREATED);

        NotificationRequest request = sent();
        assertThat(request.recipientEmail()).isNull();
        assertThat(request.recipientPhoneNumber()).isNull();
        assertThat(request.recipientName()).isEqualTo("Reader");
    }

    @Test
    void aReturnOnTimeDoesNotMentionAFine() {
        receive(sender, "LendingReturned", LENDING
                + "\"returnedDate\":\"2026-11-10\",\"daysDelayed\":0,\"fineValueInCents\":0");

        NotificationRequest request = sent();
        assertThat(request.eventType()).isEqualTo("LENDING_RETURNED");
        assertThat(request.recipientName()).isEqualTo("Alice Smith");
        assertThat(request.body()).contains("successfully returned on 2026-11-10").doesNotContain("fine");
    }

    @Test
    void aLateReturnTellsTheFine() {
        receive(sender, "LendingReturned", LENDING
                + "\"returnedDate\":\"2026-11-19\",\"daysDelayed\":4,\"fineValueInCents\":800");

        assertThat(sent().body()).contains("4 day(s) delay", "8.00 EUR");
    }

    @Test
    void anOverdueLendingIsWarnedWithTheFineSoFar() {
        receive(sender, "LendingOverdue", LENDING
                + "\"limitDate\":\"2026-11-15\",\"daysOverdue\":14,\"fineValueInCents\":2800");

        NotificationRequest request = sent();
        assertThat(request.eventType()).isEqualTo("LENDING_OVERDUE");
        assertThat(request.subject()).contains("OVERDUE NOTICE");
        assertThat(request.body()).contains("overdue by 14 day(s)", "2026-11-15", "28.00 EUR");
    }

    @Test
    void aRenewalIsNotNotified() {
        receive(sender, "LendingRenewed", LENDING + "\"limitDate\":\"2026-11-30\"");

        verify(lendingService).apply(eq("2026/10"), eq("2026/1"), any());
        verifyNoInteractions(sender);
    }

    @Test
    void anUnknownEventIsIgnored() {
        receive(sender, "LendingArchived", LENDING + "\"limitDate\":\"2026-11-30\"");

        verifyNoInteractions(sender, lendingService);
    }

    /** If the local copy fails, the message is retried: a notification already sent would be repeated. */
    @Test
    void theNotificationIsSentOnlyAfterTheLocalCopy() {
        receive(sender, "LendingCreated", CREATED);
        InOrder order = inOrder(lendingService, sender);
        order.verify(lendingService).apply(anyString(), anyString(), any());
        order.verify(sender).send(any());

        NotificationSender other = mock(NotificationSender.class);
        doThrow(new IllegalStateException("database down")).when(lendingService).apply(anyString(), anyString(), any());
        assertThatThrownBy(() -> receive(other, "LendingCreated", CREATED)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(other);
    }

    /** ASR06 of P1: a channel that fails neither stops the others nor sends the event back to the queue. */
    @Test
    void aFailingChannelDoesNotFailTheEvent() {
        NotificationSender webhook = mock(NotificationSender.class);
        doThrow(new IllegalStateException("500 from the webhook")).when(webhook).send(any());

        assertThatCode(() -> receive(new CompositeNotificationSender(List.of(webhook, sender)), "LendingCreated",
                CREATED)).doesNotThrowAnyException();
        assertThat(sent().eventType()).isEqualTo("LENDING_CREATED");
    }

    private NotificationRequest sent() {
        ArgumentCaptor<NotificationRequest> request = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(sender).send(request.capture());
        return request.getValue();
    }

    private void receive(NotificationSender channel, String eventType, String payload) {
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(), anyString(), any(Runnable.class));
        new LendingNotificationEventConsumer(channel, readerRepository, lendingService, processor,
                new DomainEventParser(new ObjectMapper().findAndRegisterModules()))
                .onLendingEventMessage(String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"payload\":{%s}}",
                        UUID.randomUUID(), eventType, payload));
    }
}
