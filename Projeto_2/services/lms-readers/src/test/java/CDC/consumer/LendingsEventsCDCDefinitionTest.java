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
import org.mockito.ArgumentCaptor;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.LendingNotificationEventConsumer;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLending;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static CDC.consumer.MessageContracts.ISO_DATE_REGEX;
import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.envelopeWithOccurredAt;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Consumer-driven contract of lms-readers with the events emitted by lms-lendings:
 * - P1 reader notifications and CQRS lending projection (LendingCreated, LendingRenewed, LendingReturned, LendingOverdue)
 * - RF2 closure Saga (ReaderLoansVerified, ReaderHasActiveLoans)
 * - RF3 lost-copy Saga (BookCopyLossReported, BookCopyLossCancelled)
 * lms-lendings verifies this pact against LendingsProducerFromPactBrokerCDCIT.
 * Running this test writes target/pacts/lms-readers-lms-lendings.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_LENDINGS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class LendingsEventsCDCDefinitionTest {

    static final String SAGA_ID = "9999cccc-8888-4777-8666-555544443333";
    static final String RF2_SAGA_ID = "f9e8d7c6-b5a4-4321-9876-543210fedcba";
    static final String LENDING_NUMBER = "2026/15";
    static final String READER_NUMBER = "2026/4";
    static final String BOOK_TITLE = "Os Maias";
    static final String ISBN = "9789720706386";
    static final String GENRE = "Romance";
    static final String OCCURRED_AT = "2026-12-22T10:15:00Z";

    private final NotificationSender notificationSender = mock(NotificationSender.class);
    private final ReaderRepository readerRepository = mock(ReaderRepository.class);
    private final ReaderLendingService readerLendingService = mock(ReaderLendingService.class);
    private final ReaderService readerService = mock(ReaderService.class);
    private final ReaderClosureSagaService closureSagaService = mock(ReaderClosureSagaService.class);
    private final OutboxWriter outboxWriter = mock(OutboxWriter.class);

    /** genre is required: without it the lending would silently not count in top5ByGenre. */
    @Pact(consumer = LMS_READERS)
    V4Pact lendingCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingCreated event")
                .withMetadata(metadata("lendings.lending.created"))
                .withContent(envelopeWithOccurredAt("LendingCreated", OCCURRED_AT, payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("bookTitle", BOOK_TITLE)
                        .stringType("isbn", ISBN)
                        .stringType("genre", GENRE)
                        .stringMatcher("limitDate", ISO_DATE_REGEX, "2027-01-06")))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact lendingRenewed(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingRenewed event")
                .withMetadata(metadata("lendings.lending.renewed"))
                .withContent(envelope("LendingRenewed", payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("readerNumber", READER_NUMBER)
                        .stringMatcher("limitDate", ISO_DATE_REGEX, "2027-01-20")))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact lendingReturned(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingReturned event")
                .withMetadata(metadata("lendings.lending.returned"))
                .withContent(envelope("LendingReturned", payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("bookTitle", BOOK_TITLE)
                        .stringMatcher("returnedDate", ISO_DATE_REGEX, "2027-01-09")
                        .integerType("daysDelayed", 3)
                        .integerType("fineValueInCents", 150)))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact lendingOverdue(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingOverdue event")
                .withMetadata(metadata("lendings.lending.overdue"))
                .withContent(envelope("LendingOverdue", payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("bookTitle", BOOK_TITLE)
                        .stringMatcher("limitDate", ISO_DATE_REGEX, "2027-01-06")
                        .integerType("daysOverdue", 2)
                        .integerType("fineValueInCents", 100)))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact readerLoansVerified(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderLoansVerified event")
                .withMetadata(metadata("lendings.reader.loans.verified"))
                .withContent(envelope("ReaderLoansVerified", payload -> payload
                        .uuid("sagaId", UUID.fromString(RF2_SAGA_ID))
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("username", "reader4@mail.com")))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact readerHasActiveLoans(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderHasActiveLoans event")
                .withMetadata(metadata("lendings.reader.has.active.loans"))
                .withContent(envelope("ReaderHasActiveLoans", payload -> payload
                        .uuid("sagaId", UUID.fromString(RF2_SAGA_ID))
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("reason", "Reader still has active loans")))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact bookCopyLossReported(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyLossReported event")
                .withMetadata(metadata("lendings.bookcopy.loss.reported"))
                .withContent(envelope("BookCopyLossReported", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("readerNumber", READER_NUMBER)))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact bookCopyLossCancelled(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyLossCancelled event")
                .withMetadata(metadata("lendings.bookcopy.loss.cancelled"))
                .withContent(envelope("BookCopyLossCancelled", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("readerNumber", READER_NUMBER)))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "lendingCreated")
    void updatesLocalCopyAndNotifiesReaderOnLendingCreated(List<V4Interaction.AsynchronousMessage> messages) {
        ReaderLending copy = new ReaderLending(LENDING_NUMBER, READER_NUMBER);
        receiveLendingEvent(messages, copy);

        assertThat(copy.getBookTitle()).isEqualTo(BOOK_TITLE);
        assertThat(copy.getIsbn()).isEqualTo(ISBN);
        assertThat(copy.getGenre()).isEqualTo(GENRE);
        assertThat(copy.getStartDate()).isEqualTo(LocalDate.of(2026, 12, 22));
        assertThat(copy.getLimitDate()).isEqualTo(LocalDate.of(2027, 1, 6));

        ArgumentCaptor<NotificationRequest> sent = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationSender).send(sent.capture());
        assertThat(sent.getValue().eventType()).isEqualTo("LENDING_CREATED");
        assertThat(sent.getValue().readerNumber()).isEqualTo(READER_NUMBER);
    }

    @Test
    @PactTestFor(pactMethod = "lendingRenewed")
    void extendsLimitDateWithoutNotifyingOnLendingRenewed(List<V4Interaction.AsynchronousMessage> messages) {
        ReaderLending copy = new ReaderLending(LENDING_NUMBER, READER_NUMBER);
        receiveLendingEvent(messages, copy);

        assertThat(copy.getLimitDate()).isEqualTo(LocalDate.of(2027, 1, 20));
        verifyNoInteractions(notificationSender);
    }

    @Test
    @PactTestFor(pactMethod = "lendingReturned")
    void registersReturnAndNotifiesReaderOnLendingReturned(List<V4Interaction.AsynchronousMessage> messages) {
        ReaderLending copy = new ReaderLending(LENDING_NUMBER, READER_NUMBER);
        receiveLendingEvent(messages, copy);

        assertThat(copy.isReturned()).isTrue();
        assertThat(copy.getReturnedDate()).isEqualTo(LocalDate.of(2027, 1, 9));

        ArgumentCaptor<NotificationRequest> sent = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationSender).send(sent.capture());
        assertThat(sent.getValue().eventType()).isEqualTo("LENDING_RETURNED");
        assertThat(sent.getValue().body()).contains("1.50 EUR");
    }

    @Test
    @PactTestFor(pactMethod = "lendingOverdue")
    void updatesFineAndNotifiesReaderOnLendingOverdue(List<V4Interaction.AsynchronousMessage> messages) {
        ReaderLending copy = new ReaderLending(LENDING_NUMBER, READER_NUMBER);
        receiveLendingEvent(messages, copy);

        assertThat(copy.getLimitDate()).isEqualTo(LocalDate.of(2027, 1, 6));

        ArgumentCaptor<NotificationRequest> sent = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationSender).send(sent.capture());
        assertThat(sent.getValue().eventType()).isEqualTo("LENDING_OVERDUE");
        assertThat(sent.getValue().body()).contains("1.00 EUR");
    }

    @Test
    @PactTestFor(pactMethod = "readerLoansVerified")
    void recordsLoansVerifiedInClosureSaga(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaEvent(messages);

        verify(closureSagaService).onLoansVerified(UUID.fromString(RF2_SAGA_ID));
    }

    @Test
    @PactTestFor(pactMethod = "readerHasActiveLoans")
    void rejectsClosureSagaWhenReaderHasActiveLoans(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaEvent(messages);

        verify(closureSagaService).onReaderHasActiveLoans(
                UUID.fromString(RF2_SAGA_ID), "Reader still has active loans");
    }

    @Test
    @PactTestFor(pactMethod = "bookCopyLossReported")
    void blocksReaderAndEnqueuesReplyOnLossReported(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaEvent(messages);

        verify(readerService).blockReaderForLoss(UUID.fromString(SAGA_ID), READER_NUMBER,
                "Lost copy on lending " + LENDING_NUMBER);
        verify(outboxWriter).enqueue(
                eq("Reader"),
                eq(READER_NUMBER),
                eq("ReaderBlocked"),
                eq("readers.reader.blocked"),
                eq(UUID.fromString(SAGA_ID)),
                any());
    }

    @Test
    @PactTestFor(pactMethod = "bookCopyLossCancelled")
    void unblocksReaderOnLossCancelled(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaEvent(messages);

        verify(readerService).unblockReaderForLossCompensation(UUID.fromString(SAGA_ID), READER_NUMBER);
    }

    @SuppressWarnings("unchecked")
    private void receiveLendingEvent(List<V4Interaction.AsynchronousMessage> messages, ReaderLending copy) {
        assertThat(messages).hasSize(1);
        when(readerRepository.findByReaderNumber(READER_NUMBER)).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            invocation.<Consumer<ReaderLending>>getArgument(2).accept(copy);
            return null;
        }).when(readerLendingService).apply(eq(LENDING_NUMBER), eq(READER_NUMBER), any(Consumer.class));

        new LendingNotificationEventConsumer(notificationSender, readerRepository, readerLendingService,
                passThroughProcessor(), parser())
                .onLendingEventMessage(messages.get(0).contentsAsString());
    }

    private void receiveSagaEvent(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new ReaderDomainEventsConsumer(readerService, closureSagaService, mock(ReaderLendingService.class),
                passThroughProcessor(), parser(),
                outboxWriter, new RabbitmqProperties())
                .onSagaEventMessage(messages.get(0).contentsAsString());
    }
}
