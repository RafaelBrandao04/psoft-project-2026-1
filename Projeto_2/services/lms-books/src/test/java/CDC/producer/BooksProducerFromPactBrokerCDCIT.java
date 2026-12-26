package CDC.producer;

import au.com.dius.pact.core.model.Interaction;
import au.com.dius.pact.core.model.Pact;
import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import au.com.dius.pact.provider.junitsupport.loader.PactBrokerAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The same verification as {@link BooksProducerCDCIT}, against the pacts published in the Pact Broker by every
 * consumer of the catalogue events (profile pact-producer-tests; not in the default build, which has no broker).
 */
@Provider(BooksProducerCDCIT.PROVIDER)
@PactBroker(url = "${pactbroker.url:http://localhost:9292}",
        authentication = @PactBrokerAuth(username = "${pactbroker.auth.username:admin}",
                password = "${pactbroker.auth.password:admin}"))
public class BooksProducerFromPactBrokerCDCIT {

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyCatalogEvent(Pact pact, Interaction interaction, PactVerificationContext context) {
        context.verifyInteraction();
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new MessageTestTarget());
    }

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

    @PactVerifyProvider("a BookCopyMarkedLost event")
    public MessageAndMetadata copyMarkedLost() {
        return CatalogEventMessages.copyMarkedLost();
    }
}
