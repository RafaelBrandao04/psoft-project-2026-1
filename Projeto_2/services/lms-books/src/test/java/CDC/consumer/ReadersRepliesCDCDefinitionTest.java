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
import pt.psoft.g1.psoftg1.genremanagement.infrastructure.messaging.GenreConsolidationEventsConsumer;
import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.util.List;
import java.util.UUID;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.amqpMessage;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-books with the RF1 replies of lms-readers (Saga of the genre consolidation): what
 * lms-books needs to close its step. lms-readers verifies this pact against the code that writes the replies.
 * Running this test writes target/pacts/lms-books-lms-readers.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_READERS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class ReadersRepliesCDCDefinitionTest {

    static final String SAGA_ID = "7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11";

    private final GenreConsolidationService consolidationService = mock(GenreConsolidationService.class);

    @Pact(consumer = LMS_BOOKS)
    V4Pact readersUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a GenreConsolidationReadersUpdated event")
                .withMetadata(metadata("readers.genre.consolidation.updated"))
                .withContent(envelope("GenreConsolidationReadersUpdated", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .integerType("updatedReadersCount", 3)))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS)
    V4Pact readersFailed(MessagePactBuilder builder) {
        return builder.expectsToReceive("a GenreConsolidationReadersFailed event")
                .withMetadata(metadata("readers.genre.consolidation.failed"))
                .withContent(envelope("GenreConsolidationReadersFailed", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("errorReason", "Genre 'Fantasia' not found in reader interests")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "readersUpdated")
    void closesTheCatalogueStepWithTheNumberOfReadersUpdated(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(consolidationService).onReadersUpdated(UUID.fromString(SAGA_ID), 3);
    }

    @Test
    @PactTestFor(pactMethod = "readersFailed")
    void failsTheSagaWithTheReasonGivenByReaders(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(consolidationService).onReadersFailed(UUID.fromString(SAGA_ID),
                "Genre 'Fantasia' not found in reader interests");
    }

    /** The real listener of the lms-books.sagas queue; the idempotency store only runs the effect. */
    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class));
        new GenreConsolidationEventsConsumer(MessageContracts.parser(), processor, consolidationService)
                .onSagaEventMessage(amqpMessage(messages.get(0).contentsAsString()));
    }
}
