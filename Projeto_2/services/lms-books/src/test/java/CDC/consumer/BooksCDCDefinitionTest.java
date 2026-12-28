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
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjection;
import pt.psoft.g1.psoftg1.shared.events.AuthorEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookCopyEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookEventPayload;
import pt.psoft.g1.psoftg1.shared.events.FeatureReleaseEventPayload;

import java.util.List;

import static CDC.consumer.CatalogEventContract.CONSUMER;
import static CDC.consumer.CatalogEventContract.PROVIDER;
import static CDC.consumer.CatalogEventContract.amqpMessage;
import static CDC.consumer.CatalogEventContract.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of the query side of lms-books with the catalogue events of the command side. The two
 * roles are deployed and scaled separately (TM-01), so the contract is what lets one change without the other.
 * Running this test writes target/pacts/lms-books-query-lms-books.json, which
 * {@code BooksProducerCDCIT} verifies against the code that produces the events.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = PROVIDER, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BooksCDCDefinitionTest {

    private final CatalogProjection projection = CatalogEventContract.projection();

    @Pact(consumer = CONSUMER)
    V4Pact bookCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BOOK_CREATED event").withMetadata(metadata("books.book.created"))
                .withContent(envelope("BOOK_CREATED", CatalogEventContract::book)).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact bookUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BOOK_UPDATED event").withMetadata(metadata("books.book.updated"))
                .withContent(envelope("BOOK_UPDATED", CatalogEventContract::book)).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact authorCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("an AuthorCreated event").withMetadata(metadata("books.author.created"))
                .withContent(envelope("AuthorCreated", CatalogEventContract::author)).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact authorUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("an AuthorUpdated event").withMetadata(metadata("books.author.updated"))
                .withContent(envelope("AuthorUpdated", CatalogEventContract::author)).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact copyAdded(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyAdded event").withMetadata(metadata("books.bookcopy.added"))
                .withContent(envelope("BookCopyAdded", p -> CatalogEventContract.copy(p, "AVAILABLE"))).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact copyStatusChanged(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyStatusChanged event").withMetadata(metadata("books.bookcopy.status.changed"))
                .withContent(envelope("BookCopyStatusChanged", p -> CatalogEventContract.copy(p, "LENT")))
                .toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact copyMarkedLost(MessagePactBuilder builder) {
        return builder.expectsToReceive("a BookCopyMarkedLost event").withMetadata(metadata("books.bookcopy.marked.lost"))
                .withContent(envelope("BookCopyMarkedLost", p -> CatalogEventContract.copy(p, "LOST"))).toPact();
    }

    @Pact(consumer = CONSUMER)
    V4Pact featureReleaseChanged(MessagePactBuilder builder) {
        return builder.expectsToReceive("a FeatureReleaseChanged event")
                .withMetadata(metadata("books.feature.release.changed"))
                .withContent(envelope("FeatureReleaseChanged", CatalogEventContract::featureRelease)).toPact();
    }

    @Test
    @PactTestFor(pactMethod = "bookCreated")
    void readsBookCreated(List<V4Interaction.AsynchronousMessage> messages) {
        assertBook(messages);
    }

    @Test
    @PactTestFor(pactMethod = "bookUpdated")
    void readsBookUpdated(List<V4Interaction.AsynchronousMessage> messages) {
        assertBook(messages);
    }

    @Test
    @PactTestFor(pactMethod = "authorCreated")
    void readsAuthorCreated(List<V4Interaction.AsynchronousMessage> messages) {
        assertAuthor(messages);
    }

    @Test
    @PactTestFor(pactMethod = "authorUpdated")
    void readsAuthorUpdated(List<V4Interaction.AsynchronousMessage> messages) {
        assertAuthor(messages);
    }

    @Test
    @PactTestFor(pactMethod = "copyAdded")
    void readsCopyAdded(List<V4Interaction.AsynchronousMessage> messages) {
        assertCopy(messages, "AVAILABLE");
    }

    @Test
    @PactTestFor(pactMethod = "copyStatusChanged")
    void readsCopyStatusChanged(List<V4Interaction.AsynchronousMessage> messages) {
        assertCopy(messages, "LENT");
    }

    @Test
    @PactTestFor(pactMethod = "copyMarkedLost")
    void readsCopyMarkedLost(List<V4Interaction.AsynchronousMessage> messages) {
        assertCopy(messages, "LOST");
    }

    @Test
    @PactTestFor(pactMethod = "featureReleaseChanged")
    void readsFeatureReleaseChanged(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        ArgumentCaptor<FeatureReleaseEventPayload> event = ArgumentCaptor.forClass(FeatureReleaseEventPayload.class);
        verify(projection).applyFeatureRelease(event.capture());
        assertThat(event.getValue().feature()).isEqualTo("related-books");
        assertThat(event.getValue().stage()).isEqualTo("BETA");
        assertThat(event.getValue().betaUsers()).containsExactly("joao@gmail.com");
        assertThat(event.getValue().changedAt()).isNotNull();
        assertThat(event.getValue().version()).isEqualTo(1L);
    }

    private void assertBook(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        ArgumentCaptor<BookEventPayload> event = ArgumentCaptor.forClass(BookEventPayload.class);
        verify(projection).applyBook(event.capture());
        assertThat(event.getValue().isbn()).isEqualTo("9782826012092");
        assertThat(event.getValue().version()).isEqualTo(3L);
        assertThat(event.getValue().authors()).extracting(BookEventPayload.AuthorRef::name)
                .containsExactly("Ana Teresa Pereira");
    }

    private void assertAuthor(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        ArgumentCaptor<AuthorEventPayload> event = ArgumentCaptor.forClass(AuthorEventPayload.class);
        verify(projection).applyAuthor(event.capture());
        assertThat(event.getValue().authorNumber()).isEqualTo(1L);
        assertThat(event.getValue().version()).isEqualTo(2L);
    }

    private void assertCopy(List<V4Interaction.AsynchronousMessage> messages, String status) {
        receive(messages);
        ArgumentCaptor<BookCopyEventPayload> event = ArgumentCaptor.forClass(BookCopyEventPayload.class);
        verify(projection).applyCopy(event.capture());
        assertThat(event.getValue().copyId()).isEqualTo("COPY-9782826012092-01");
        assertThat(event.getValue().status()).isEqualTo(status);
    }

    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        CatalogEventContract.consumer(projection).onCatalogEventMessage(amqpMessage(messages.get(0).contentsAsString()));
    }
}
