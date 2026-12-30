package CDC.consumer;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import pt.psoft.g1.psoftg1.inventorymanagement.infrastructure.messaging.BookInventoryEventsConsumer;
import pt.psoft.g1.psoftg1.inventorymanagement.services.BookCopyService;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.amqpMessage;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.orderedEnvelope;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-books with the events of lms-lendings that change a book copy: the RF3 Saga request
 * and its compensation, and the start and end of a lending. The copyId is what lms-books acts on, so it is required in
 * all four (in the lending events too: without it the inventory would not follow the lendings). Identifiers are only
 * required to be strings: lms-books does not parse them (Tolerant Reader). lms-lendings verifies this pact against the
 * code that writes the events. Running this test writes target/pacts/lms-books-lms-lendings.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_LENDINGS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class LendingsEventsCDCDefinitionTest {

    static final String SAGA_ID = "3f0c8d52-6a0e-4c58-9a4e-0d6b1a7c2e90";
    static final String ISBN = "9782826012092";
    static final String COPY_ID = "COPY-9782826012092-01";
    static final String LENDING_NUMBER = "2026/7";

    private final BookCopyService copyService = mock(BookCopyService.class);

    @Pact(consumer = LMS_BOOKS)
    V4Pact lossReported(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyLossReported event")
                .withMetadata(metadata("lendings.bookcopy.loss.reported"))
                .withContent(envelope("BookCopyLossReported", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("isbn", ISBN)
                        .stringType("copyId", COPY_ID)
                        .stringType("lendingNumber", LENDING_NUMBER)))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS)
    V4Pact lossCancelled(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyLossCancelled event")
                .withMetadata(metadata("lendings.bookcopy.loss.cancelled"))
                .withContent(envelope("BookCopyLossCancelled", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("copyId", COPY_ID)))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS)
    V4Pact lendingCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingCreated event")
                .withMetadata(metadata("lendings.lending.created"))
                .withContent(orderedEnvelope("LendingCreated", LendingsEventsCDCDefinitionTest::lending))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS)
    V4Pact lendingReturned(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingReturned event")
                .withMetadata(metadata("lendings.lending.returned"))
                .withContent(envelope("LendingReturned", LendingsEventsCDCDefinitionTest::lending))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "lossReported")
    void marksTheReportedCopyAsLost(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(copyService).markLost(UUID.fromString(SAGA_ID), ISBN, COPY_ID, LENDING_NUMBER);
    }

    @Test
    @PactTestFor(pactMethod = "lossCancelled")
    void revertsTheLossOfTheCopy(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(copyService).revertLoss(UUID.fromString(SAGA_ID), COPY_ID);
    }

    @Test
    @PactTestFor(pactMethod = "lendingCreated")
    void lendsTheCopy(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(copyService).lend(eq(COPY_ID), eq(LENDING_NUMBER), eq(Instant.parse("2026-12-30T10:15:30.123Z")));
    }

    @Test
    @PactTestFor(pactMethod = "lendingReturned")
    void givesTheCopyBack(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(copyService).giveBack(COPY_ID, LENDING_NUMBER);
    }

    private static void lending(au.com.dius.pact.consumer.dsl.PactDslJsonBody payload) {
        payload.stringType("lendingNumber", LENDING_NUMBER)
                .stringType("copyId", COPY_ID);
    }

    /** The real listener of the lms-books.inventory queue; the idempotency store only runs the effect. */
    @SuppressWarnings("unchecked")
    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class));
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class),
                any(Consumer.class));
        new BookInventoryEventsConsumer(MessageContracts.parser(), processor, copyService,
                mock(CatalogEventPublisher.class))
                .onInventoryEventMessage(amqpMessage(messages.get(0).contentsAsString()));
    }
}
