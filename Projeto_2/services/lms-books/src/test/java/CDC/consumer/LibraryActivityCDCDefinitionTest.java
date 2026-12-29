package CDC.consumer;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslJsonRootValue;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import pt.psoft.g1.psoftg1.catalogquery.projection.LibraryActivityConsumer;
import pt.psoft.g1.psoftg1.catalogquery.projection.LibraryActivityProjection;
import pt.psoft.g1.psoftg1.catalogquery.projection.ReadModelBootstrap;

import java.util.List;

import static CDC.consumer.MessageContracts.LMS_BOOKS;
import static CDC.consumer.MessageContracts.LMS_BOOKS_QUERY;
import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.amqpMessage;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * What the statistics and the suggestions of the query side need from lms-lendings, lms-readers and lms-books. The
 * dates are required as ISO-8601 days, the interests and the version of the reader are required too: without them the
 * suggestions would stop following the reader and nothing would fail. Running this test writes one pact per provider
 * (target/pacts/lms-books-query-lms-lendings.json, -lms-readers.json and -lms-books.json).
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
class LibraryActivityCDCDefinitionTest {

    private static final String ISO_DAY = "^\\d{4}-\\d{2}-\\d{2}$";
    private static final String ISBN = "9782826012092";
    private static final String LENDING_NUMBER = "2026/7";

    private final LibraryActivityProjection projection = mock(LibraryActivityProjection.class);

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_LENDINGS)
    V4Pact lendingCreated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingCreated event")
                .withMetadata(metadata("lendings.lending.created"))
                .withContent(envelope("LendingCreated", payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("isbn", ISBN)
                        .stringMatcher("startDate", ISO_DAY, "2026-12-01")))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_LENDINGS)
    V4Pact lendingReturned(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingReturned event")
                .withMetadata(metadata("lendings.lending.returned"))
                .withContent(envelope("LendingReturned", payload -> payload
                        .stringType("lendingNumber", LENDING_NUMBER)
                        .stringType("isbn", ISBN)
                        .stringMatcher("returnedDate", ISO_DAY, "2026-12-11")))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_LENDINGS)
    V4Pact lendingHistory(MessagePactBuilder builder) {
        return builder.expectsToReceive("a LendingHistorySnapshot event")
                .withMetadata(metadata("lendings.history.snapshot"))
                .withContent(envelope("LendingHistorySnapshot", payload -> payload
                        .booleanType("last", true)
                        .minArrayLike("lendings", 1)
                            .stringType("lendingNumber", LENDING_NUMBER)
                            .stringType("isbn", ISBN)
                            .stringMatcher("startDate", ISO_DAY, "2026-12-01")
                            .stringMatcher("returnedDate", ISO_DAY, "2026-12-11")
                            .closeObject()
                        .closeArray()))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_READERS)
    V4Pact readerRegistered(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderRegistered event")
                .withMetadata(metadata("readers.reader.registered"))
                .withContent(envelope("ReaderRegistered", LibraryActivityCDCDefinitionTest::reader))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_READERS)
    V4Pact readerUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderUpdated event")
                .withMetadata(metadata("readers.reader.updated"))
                .withContent(envelope("ReaderUpdated", LibraryActivityCDCDefinitionTest::reader))
                .toPact();
    }

    @Pact(consumer = LMS_BOOKS_QUERY, provider = LMS_BOOKS)
    V4Pact genreConsolidated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a GenreConsolidated event")
                .withMetadata(metadata("books.genre.consolidated"))
                .withContent(envelope("GenreConsolidated", payload -> payload
                        .stringType("sourceGenre", "Infantil")
                        .stringType("targetGenre", "Juvenil")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "lendingCreated", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void countsTheLending(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(projection).lendingStarted(LENDING_NUMBER, ISBN, "2026-12-01");
    }

    @Test
    @PactTestFor(pactMethod = "lendingReturned", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void knowsWhenTheLendingEnded(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(projection).lendingReturned(LENDING_NUMBER, ISBN, "2026-12-11");
    }

    @Test
    @PactTestFor(pactMethod = "lendingHistory", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void receivesTheLendingsItHadMissed(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        ArgumentCaptor<JsonNode> page = ArgumentCaptor.forClass(JsonNode.class);
        verify(projection).lendingHistory(page.capture());
        assertThat(page.getValue().path("last").asBoolean()).isTrue();
        assertThat(page.getValue().at("/lendings/0/returnedDate").asText()).isEqualTo("2026-12-11");
    }

    @Test
    @PactTestFor(pactMethod = "readerRegistered", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void knowsTheInterestsOfANewReader(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verifyReader();
    }

    @Test
    @PactTestFor(pactMethod = "readerUpdated", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void followsTheInterestsOfTheReader(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verifyReader();
    }

    @Test
    @PactTestFor(pactMethod = "genreConsolidated", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
    void renamesTheConsolidatedGenreInTheInterests(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);
        verify(projection).genreConsolidated("Infantil", "Juvenil");
    }

    private static void reader(PactDslJsonBody payload) {
        payload.stringType("readerNumber", "2026/1")
                .stringType("username", "manuel@gmail.com")
                .eachLike("interests", PactDslJsonRootValue.stringType("Infantil"))
                .integerType("version", 1L);
    }

    private void verifyReader() {
        ArgumentCaptor<JsonNode> payload = ArgumentCaptor.forClass(JsonNode.class);
        verify(projection).readerInterests(payload.capture());
        assertThat(payload.getValue().path("username").asText()).isEqualTo("manuel@gmail.com");
        assertThat(payload.getValue().at("/interests/0").asText()).isEqualTo("Infantil");
    }

    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new LibraryActivityConsumer(MessageContracts.parser(), projection, mock(ReadModelBootstrap.class))
                .onActivityMessage(amqpMessage(messages.get(0).contentsAsString()));
    }
}
