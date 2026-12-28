package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;

/**
 * Every message lms-books (command side) publishes, by the interaction description the consumers use in their pacts:
 * "a(n) &lt;eventType&gt; event" (events catalogue, section "Contratos CDC"). Pact finds these methods by that
 * description, for the pacts in target/pacts ({@link BooksProducerCDCIT}) and in the broker
 * ({@link BooksProducerFromPactBrokerCDCIT}). A description with no consumer yet costs nothing.
 */
public class BooksMessageProviders {

    // Catalogue (TM-01): lms-books-query, and any other consumer of the catalogue

    @PactVerifyProvider("a BOOK_CREATED event")
    public MessageAndMetadata bookCreated() {
        return CatalogEventMessages.bookCreated();
    }

    @PactVerifyProvider("a BOOK_UPDATED event")
    public MessageAndMetadata bookUpdated() {
        return CatalogEventMessages.bookUpdated();
    }

    @PactVerifyProvider("an AuthorCreated event")
    public MessageAndMetadata authorCreated() {
        return CatalogEventMessages.authorCreated();
    }

    @PactVerifyProvider("an AuthorUpdated event")
    public MessageAndMetadata authorUpdated() {
        return CatalogEventMessages.authorUpdated();
    }

    @PactVerifyProvider("a BookCopyAdded event")
    public MessageAndMetadata copyAdded() {
        return CatalogEventMessages.copyAdded();
    }

    @PactVerifyProvider("a BookCopyStatusChanged event")
    public MessageAndMetadata copyStatusChanged() {
        return CatalogEventMessages.copyStatusChanged();
    }

    // Beta release (#51): the stage and audiences of a feature, applied by every query replica

    @PactVerifyProvider("a FeatureReleaseChanged event")
    public MessageAndMetadata featureReleaseChanged() {
        return CatalogEventMessages.featureReleaseChanged();
    }

    // RF3 replies to lms-lendings (BookCopyMarkedLost also feeds the read model)

    @PactVerifyProvider("a BookCopyMarkedLost event")
    public MessageAndMetadata copyMarkedLost() {
        return CatalogEventMessages.copyMarkedLost();
    }

    @PactVerifyProvider("a BookCopyMarkLostFailed event")
    public MessageAndMetadata copyMarkLostFailed() {
        return SagaEventMessages.copyMarkLostFailed();
    }

    // RF1 Saga with lms-readers

    @PactVerifyProvider("a GenreConsolidationRequested event")
    public MessageAndMetadata genreConsolidationRequested() {
        return SagaEventMessages.genreConsolidationRequested();
    }

    @PactVerifyProvider("a GenreConsolidationCancelled event")
    public MessageAndMetadata genreConsolidationCancelled() {
        return SagaEventMessages.genreConsolidationCancelled();
    }

    @PactVerifyProvider("a GenreConsolidated event")
    public MessageAndMetadata genreConsolidated() {
        return SagaEventMessages.genreConsolidated();
    }
}
