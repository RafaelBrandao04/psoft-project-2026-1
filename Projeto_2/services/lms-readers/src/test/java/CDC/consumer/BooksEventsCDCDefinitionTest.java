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
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.util.List;
import java.util.UUID;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Consumer-driven contract of lms-readers with the RF1 genre-consolidation events published by lms-books.
 * lms-books verifies this pact against BooksMessageProviders.
 * Running this test writes target/pacts/lms-readers-lms-books.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_BOOKS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BooksEventsCDCDefinitionTest {

    static final String SAGA_ID = "7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11";

    private final ReaderService readerService = mock(ReaderService.class);
    private final OutboxWriter outboxWriter = mock(OutboxWriter.class);

    @Pact(consumer = LMS_READERS)
    V4Pact genreConsolidationRequested(MessagePactBuilder builder) {
        return builder.expectsToReceive("a GenreConsolidationRequested event")
                .withMetadata(metadata("books.genre.consolidation.requested"))
                .withContent(envelope("GenreConsolidationRequested", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("sourceGenre", "Infantil")
                        .stringType("targetGenre", "Juvenil")))
                .toPact();
    }

    @Pact(consumer = LMS_READERS)
    V4Pact genreConsolidationCancelled(MessagePactBuilder builder) {
        return builder.expectsToReceive("a GenreConsolidationCancelled event")
                .withMetadata(metadata("books.genre.consolidation.cancelled"))
                .withContent(envelope("GenreConsolidationCancelled", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "genreConsolidationRequested")
    void consolidatesReaderGenreInterestsAndEnqueuesReply(List<V4Interaction.AsynchronousMessage> messages) {
        when(readerService.consolidateGenreInterests(UUID.fromString(SAGA_ID), "Infantil", "Juvenil")).thenReturn(3);

        receiveGenreEvent(messages);

        verify(readerService).consolidateGenreInterests(UUID.fromString(SAGA_ID), "Infantil", "Juvenil");
        verify(outboxWriter).enqueue(
                eq("GenreConsolidationSaga"),
                eq(SAGA_ID),
                eq("GenreConsolidationReadersUpdated"),
                eq("readers.genre.consolidation.updated"),
                eq(UUID.fromString(SAGA_ID)),
                any());
    }

    @Test
    @PactTestFor(pactMethod = "genreConsolidationCancelled")
    void compensatesGenreConsolidationOnCancellation(List<V4Interaction.AsynchronousMessage> messages) {
        receiveGenreEvent(messages);

        verify(readerService).revertGenreConsolidation(UUID.fromString(SAGA_ID));
    }

    private void receiveGenreEvent(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new ReaderDomainEventsConsumer(readerService,
                mock(pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService.class),
                mock(ReaderLendingService.class), passThroughProcessor(), parser(), outboxWriter,
                new RabbitmqProperties())
                .onGenreEventMessage(messages.get(0).contentsAsString());
    }
}
