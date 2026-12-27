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
 * Provider side of the contract of the query side of lms-books (its snapshot request, read by the command side),
 * against the pact generated in this build. {@link QueryProducerFromPactBrokerCDCIT} does the same against the broker.
 */
@Provider(QueryProducerCDCIT.PROVIDER)
@PactFolder("target/pacts")
public class QueryProducerCDCIT {

    static final String PROVIDER = "lms-books-query";

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyMessage(Pact pact, Interaction interaction, PactVerificationContext context) {
        context.verifyInteraction();
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new MessageTestTarget(List.of(QueryMessageProviders.class.getPackageName())));
    }
}
