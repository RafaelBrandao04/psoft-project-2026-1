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
 * The verification of {@link QueryProducerCDCIT} against the pacts every consumer of lms-books-query published in the Pact
 * Broker. Run by the CI pipeline after the build (not by {@code verify}, which has no broker), with
 * -Dpact.provider.version=&lt;commit&gt; -Dpact.provider.branch=&lt;branch&gt; -Dpact.verifier.publishResults=true, so the
 * result is recorded in the broker for can-i-deploy. The broker URL and credentials come from the environment variables
 * PACT_BROKER_URL, PACT_BROKER_USERNAME and PACT_BROKER_PASSWORD (the defaults are the local broker of
 * infra/PactDockerCompose.yml), so the password is never on a command line.
 */
@Provider(QueryProducerCDCIT.PROVIDER)
@PactBroker(url = "${PACT_BROKER_URL:http://localhost:9292}",
        authentication = @PactBrokerAuth(username = "${PACT_BROKER_USERNAME:admin}",
                password = "${PACT_BROKER_PASSWORD:admin}"),
        providerBranch = "${pact.provider.branch:main}",
        enablePendingPacts = "${pactbroker.enablePending:true}")
public class QueryProducerFromPactBrokerCDCIT {

    /**
     * The pacts of the consumers' main branch (what they are about to release) and of every consumer version deployed
     * or released in an environment (what is running and must keep working).
     */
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
        context.setTarget(new MessageTestTarget(List.of(QueryMessageProviders.class.getPackageName())));
    }
}
