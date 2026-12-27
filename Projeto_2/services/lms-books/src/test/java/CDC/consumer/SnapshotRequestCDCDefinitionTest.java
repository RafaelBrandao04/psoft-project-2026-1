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
import pt.psoft.g1.psoftg1.shared.events.CatalogSnapshotRequestConsumer;
import pt.psoft.g1.psoftg1.shared.events.CatalogSnapshotService;

import java.time.Duration;
import java.util.List;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_BOOKS_QUERY;
import static CDC.consumer.MessageContracts.amqpMessage;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of the command side of lms-books with the snapshot request of the query side, the other
 * direction of TM-01 (the two roles are deployed separately). The command side only needs to recognise the event: the
 * reason in the payload is for the logs, so it is not part of the contract. Running this test writes
 * target/pacts/lms-books-lms-books-query.json, which {@code QueryProducerCDCIT} verifies.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_BOOKS_QUERY, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class SnapshotRequestCDCDefinitionTest {

    @Pact(consumer = LMS_BOOKS)
    V4Pact snapshotRequested(MessagePactBuilder builder) {
        return builder.expectsToReceive("a CatalogSnapshotRequested event")
                .withMetadata(metadata("books.catalog.snapshot.requested"))
                .withContent(envelope("CatalogSnapshotRequested", payload -> {
                }))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "snapshotRequested")
    void republishesTheCatalogue(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        CatalogSnapshotService snapshotService = mock(CatalogSnapshotService.class);

        new CatalogSnapshotRequestConsumer(MessageContracts.parser(), snapshotService, Duration.ofSeconds(30))
                .onSnapshotRequest(amqpMessage(messages.get(0).contentsAsString()));

        verify(snapshotService).republishAll();
    }
}
