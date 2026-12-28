package CDC.producer;

import au.com.dius.pact.core.model.Interaction;
import au.com.dius.pact.core.model.Pact;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import au.com.dius.pact.provider.junitsupport.loader.PactBrokerAuth;
import au.com.dius.pact.provider.junitsupport.loader.PactBrokerConsumerVersionSelectors;
import au.com.dius.pact.provider.junitsupport.loader.SelectorBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

/**
 * Provider verification of lms-lendings against every pact published for it in the Pact Broker (lms-books: copy state
 * and RF3; lms-readers: notifications and RF3; lms-authnusers: RF2). Excluded from the regular {@code mvnw verify} and
 * run by the Contracts stage of {@code Projeto_2/ci/service-pipeline.groovy}.
 */
@Provider("lms-lendings")
@PactBroker(url = "${PACT_BROKER_URL:http://localhost:9292}",
        authentication = @PactBrokerAuth(username = "${PACT_BROKER_USERNAME:admin}",
                password = "${PACT_BROKER_PASSWORD:admin}"),
        providerBranch = "${pact.provider.branch:main}",
        enablePendingPacts = "${pactbroker.enablePending:true}")
public class LendingsProducerFromPactBrokerCDCIT {

    @PactBrokerConsumerVersionSelectors
    public static SelectorBuilder consumerVersionSelectors() {
        return new SelectorBuilder().mainBranch().deployedOrReleased();
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyMessage(Pact pact, Interaction interaction, PactVerificationContext context) {
        context.verifyInteraction();
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new MessageTestTarget(List.of(LendingsMessageProviders.class.getPackageName())));
    }
}
