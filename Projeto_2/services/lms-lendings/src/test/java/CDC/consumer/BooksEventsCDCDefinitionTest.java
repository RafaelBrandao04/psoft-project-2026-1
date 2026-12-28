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
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.lendingmanagement.messaging.LendingSagaEventsConsumer;
import pt.psoft.g1.psoftg1.lendingmanagement.services.BookCopyLossService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService;
import pt.psoft.g1.psoftg1.replicas.messaging.ReplicaEventsConsumer;
import pt.psoft.g1.psoftg1.replicas.services.ReplicaService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.util.List;
import java.util.UUID;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-lendings with the events of lms-books: what the local replica of books and copies
 * reads, and the replies to the RF3 Saga (Tolerant Reader). lms-books verifies it against BooksMessageProviders.
 * Running this test writes target/pacts/lms-lendings-lms-books.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_BOOKS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BooksEventsCDCDefinitionTest {

    static final String SAGA_ID = "9999cccc-8888-4777-8666-555544443333";
    static final String ISBN = "9782826012092";
    static final String COPY_ID = "COPY-9782826012092-01";

    private final ReplicaService replicaService = mock(ReplicaService.class);
    private final BookCopyLossService lossService = mock(BookCopyLossService.class);

    @Pact(consumer = LMS_LENDINGS)
    V4Pact bookCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BOOK_CREATED event")
                .withMetadata(metadata("books.book.created"))
                .withContent(envelope("BOOK_CREATED", payload -> payload
                        .stringType("isbn", ISBN)
                        .stringType("title", "O Principezinho")
                        .stringType("genre", "Infantil")
                        .integerType("version", 0L)))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact bookUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BOOK_UPDATED event")
                .withMetadata(metadata("books.book.updated"))
                .withContent(envelope("BOOK_UPDATED", payload -> payload
                        .stringType("isbn", ISBN)
                        .stringType("title", "O Principezinho")
                        .stringType("genre", "Infantil")
                        .integerType("version", 1L)))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact copyAdded(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyAdded event")
                .withMetadata(metadata("books.bookcopy.added"))
                .withContent(envelope("BookCopyAdded", payload -> payload
                        .stringType("isbn", ISBN)
                        .stringType("copyId", COPY_ID)
                        .stringType("status", "AVAILABLE")
                        .integerType("version", 0L)))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact copyStatusChanged(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyStatusChanged event")
                .withMetadata(metadata("books.bookcopy.status.changed"))
                .withContent(envelope("BookCopyStatusChanged", payload -> payload
                        .stringType("isbn", ISBN)
                        .stringType("copyId", COPY_ID)
                        .stringType("status", "LENT")
                        .integerType("version", 1L)))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "bookCreated")
    void replicatesANewBook(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyBook(ISBN, "O Principezinho", "Infantil", 0L);
    }

    @Test
    @PactTestFor(pactMethod = "bookUpdated")
    void replicatesABookChange(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyBook(ISBN, "O Principezinho", "Infantil", 1L);
    }

    @Test
    @PactTestFor(pactMethod = "copyAdded")
    void replicatesANewCopy(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyCopy(COPY_ID, ISBN, "AVAILABLE", 0L);
    }

    @Test
    @PactTestFor(pactMethod = "copyStatusChanged")
    void replicatesACopyStatus(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyCopy(COPY_ID, ISBN, "LENT", 1L);
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact copyMarkedLost(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyMarkedLost event")
                .withMetadata(metadata("books.bookcopy.marked.lost"))
                .withContent(envelope("BookCopyMarkedLost", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("isbn", ISBN)
                        .stringType("copyId", COPY_ID)
                        .stringValue("status", "LOST")
                        .integerType("version", 2L)))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact copyMarkLostFailed(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyMarkLostFailed event")
                .withMetadata(metadata("books.bookcopy.mark.lost.failed"))
                .withContent(envelope("BookCopyMarkLostFailed", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("errorReason", "COPY_ALREADY_LOST")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "copyMarkedLost")
    void confirmsTheLostCopyAndReplicatesIt(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaReply(messages);
        verify(replicaService).applyCopy(COPY_ID, ISBN, "LOST", 2L);
        verify(lossService).copyMarkedLost(UUID.fromString(SAGA_ID));
    }

    @Test
    @PactTestFor(pactMethod = "copyMarkLostFailed")
    void failsTheSagaWhenTheCopyIsRefused(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaReply(messages);
        verify(lossService).participantFailed(UUID.fromString(SAGA_ID), "lms-books", "COPY_ALREADY_LOST");
    }

    private void receiveSagaReply(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new LendingSagaEventsConsumer(passThroughProcessor(), parser(), mock(ReaderClosureService.class), lossService,
                replicaService, mock(OutboxWriter.class), new RabbitmqProperties())
                .onSagaMessage(messages.get(0).contentsAsString());
    }

    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new ReplicaEventsConsumer(passThroughProcessor(), parser(), replicaService)
                .onCatalogMessage(messages.get(0).contentsAsString());
    }
}
