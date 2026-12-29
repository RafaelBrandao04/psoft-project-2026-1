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
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.LibrarySnapshotRequestConsumer;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderSnapshotService;

import java.time.Duration;
import java.util.List;

import static CDC.consumer.MessageContracts.LMS_BOOKS_QUERY;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * The query side of lms-books asks for the interests of the readers. Running this test writes
 * target/pacts/lms-readers-lms-books-query.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_BOOKS_QUERY, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class LibrarySnapshotCDCDefinitionTest {

    @Pact(consumer = LMS_READERS)
    V4Pact snapshotRequested(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LibrarySnapshotRequested event")
                .withMetadata(metadata("books.library.snapshot.requested"))
                .withContent(envelope("LibrarySnapshotRequested", payload -> { }))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "snapshotRequested")
    void publishesTheReaders(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        ReaderSnapshotService snapshotService = mock(ReaderSnapshotService.class);

        new LibrarySnapshotRequestConsumer(parser(), snapshotService, Duration.ZERO)
                .onSnapshotRequest(messages.get(0).contentsAsString());

        verify(snapshotService).republishAll();
    }
}
