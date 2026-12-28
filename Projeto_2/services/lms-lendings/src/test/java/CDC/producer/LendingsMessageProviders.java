package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.lendingmanagement.messaging.LendingSagaEventsConsumer;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumber;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingEventPublisher;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService.LoansVerification;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Every message lms-lendings publishes, by the interaction description of the consumers' pacts: "a(n) &lt;eventType&gt;
 * event". Each method runs the production code that writes the event into the outbox (LendingEventPublisher, the
 * Saga consumer) and returns exactly what OutboxRelay sends. The RF3 Saga events (BookCopyLossReported / Cancelled)
 * come with #40.
 */
public class LendingsMessageProviders {

    private static final LocalDate START = LocalDate.of(2026, 12, 22);
    private static final UUID RF2_SAGA_ID = UUID.fromString("4a2f2f3e-1d55-4d7c-9a51-2b3c4d5e6f70");

    // Lending facts: lms-books (copy state) and lms-readers (notifications)

    @PactVerifyProvider("a LendingCreated event")
    public MessageAndMetadata lendingCreated() {
        return OutboxCapture.single(writer -> publisher(writer).lendingCreated(lending()));
    }

    @PactVerifyProvider("a LendingRenewed event")
    public MessageAndMetadata lendingRenewed() {
        Lending lending = lending();
        lending.renew(15, 0, START.plusDays(10));
        return OutboxCapture.single(writer -> publisher(writer).lendingRenewed(lending));
    }

    @PactVerifyProvider("a LendingReturned event")
    public MessageAndMetadata lendingReturned() {
        Lending lending = lending();
        lending.markReturned(0, "Great book", START.plusDays(18));
        return OutboxCapture.single(writer -> publisher(writer).lendingReturned(lending));
    }

    @PactVerifyProvider("a LendingOverdue event")
    public MessageAndMetadata lendingOverdue() {
        return OutboxCapture.single(writer -> publisher(writer).lendingOverdue(lending(), START.plusDays(17)));
    }

    // RF2 Saga replies (lms-readers orchestrates the closure, lms-authnusers disables the account)

    @PactVerifyProvider("a ReaderLoansVerified event")
    public MessageAndMetadata readerLoansVerified() {
        return closureAnswer(new LoansVerification(true, 0, null));
    }

    @PactVerifyProvider("a ReaderHasActiveLoans event")
    public MessageAndMetadata readerHasActiveLoans() {
        return closureAnswer(new LoansVerification(false, 2, "Reader 2026/4 has 2 active lending(s)"));
    }

    private static MessageAndMetadata closureAnswer(LoansVerification verification) {
        return OutboxCapture.single(writer -> {
            ReaderClosureService closureService = mock(ReaderClosureService.class);
            when(closureService.verifyNoActiveLoans(RF2_SAGA_ID, "2026/4")).thenReturn(verification);
            new LendingSagaEventsConsumer(passThroughProcessor(), new DomainEventParser(OutboxCapture.objectMapper()),
                    closureService, writer, new RabbitmqProperties())
                    .onSagaMessage(String.format("{\"eventId\":\"%s\",\"eventType\":\"ReaderClosureRequested\","
                                    + "\"payload\":{\"sagaId\":\"%s\",\"readerNumber\":\"2026/4\","
                                    + "\"username\":\"reader4@mail.com\"}}", UUID.randomUUID(), RF2_SAGA_ID));
        });
    }

    private static Lending lending() {
        return Lending.start(new LendingNumber(2026, 15), "2026/4", "9782826012092", "COPY-9782826012092-01",
                "O Principezinho", "Infantil", START, 15, 50, "STANDARD");
    }

    private static LendingEventPublisher publisher(OutboxWriter writer) {
        return new LendingEventPublisher(writer, new RabbitmqProperties());
    }

    @SuppressWarnings("unchecked")
    private static IdempotentEventProcessor passThroughProcessor() {
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(), anyString(), any(Runnable.class), any(Consumer.class));
        return processor;
    }
}
