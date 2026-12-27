package CDC.producer;

import au.com.dius.pact.core.model.Interaction;
import au.com.dius.pact.core.model.Pact;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

/**
 * Provider side of the lms-books contracts, against the pacts generated in this build (target/pacts): today the one of
 * the query side. {@link BooksProducerFromPactBrokerCDCIT} checks the same messages against the pacts in the broker,
 * which also hold the ones of lms-readers and lms-lendings. The messages come from {@link BooksMessageProviders}.
 */
@Provider(BooksProducerCDCIT.PROVIDER)
@PactFolder("target/pacts")
public class BooksProducerCDCIT {

    static final String PROVIDER = "lms-books";

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyMessage(Pact pact, Interaction interaction, PactVerificationContext context) {
        context.verifyInteraction();
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new MessageTestTarget(List.of(BooksMessageProviders.class.getPackageName())));
    }
}
