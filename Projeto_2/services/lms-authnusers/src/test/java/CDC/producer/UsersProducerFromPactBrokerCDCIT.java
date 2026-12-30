package CDC.producer;

import au.com.dius.pact.core.model.Interaction;
import au.com.dius.pact.core.model.Pact;
import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import au.com.dius.pact.provider.junitsupport.loader.PactBrokerAuth;
import au.com.dius.pact.provider.junitsupport.loader.PactBrokerConsumerVersionSelectors;
import au.com.dius.pact.provider.junitsupport.loader.SelectorBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import pt.psoft.g1.psoftg1.LMSUsers;
import pt.psoft.g1.psoftg1.usermanagement.model.Role;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;
import pt.psoft.g1.psoftg1.usermanagement.services.CreateUserRequest;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider verification of lms-authnusers against every pact published for it in the Pact Broker: the events lms-readers
 * consumes (UserUpdated and the RF2 replies), taken from {@link UsersMessageProviders}, and the REST requests lms-readers
 * makes (registration, login and change of the own account), replayed against the running application.
 * Excluded from regular {@code mvnw verify} and executed by the Contracts stage of
 * {@code Projeto_2/ci/service-pipeline.groovy}.
 */
@Provider("lms-authnusers")
@PactBroker(url = "${PACT_BROKER_URL:http://localhost:9292}",
        authentication = @PactBrokerAuth(username = "${PACT_BROKER_USERNAME:admin}",
                password = "${PACT_BROKER_PASSWORD:admin}"),
        providerBranch = "${pact.provider.branch:main}",
        enablePendingPacts = "${pactbroker.enablePending:true}")
@SpringBootTest(classes = LMSUsers.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class UsersProducerFromPactBrokerCDCIT {

    private static final String PASSWORD = "StrongPass1!";

    @LocalServerPort
    private int port;
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository userRepository;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @PactBrokerConsumerVersionSelectors
    public static SelectorBuilder consumerVersionSelectors() {
        return new SelectorBuilder().mainBranch().deployedOrReleased();
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyContract(Pact pact, Interaction interaction, PactVerificationContext context) {
        context.verifyInteraction();
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(context.getInteraction().isSynchronousRequestResponse()
                ? new HttpTestTarget("localhost", port)
                : new MessageTestTarget(List.of(UsersMessageProviders.class.getPackageName())));
    }

    // Provider states of the REST interactions (lms-readers: UsersAccountsCDCDefinitionTest)

    @State("there is no account with the username")
    void noAccount(Map<String, Object> params) {
        removeAccount((String) params.get("username"));
    }

    /** The token replaces the example one in the Authorization header of the request. */
    @State("there is a reader account")
    Map<String, Object> readerAccount(Map<String, Object> params) {
        String username = (String) params.get("username");
        String password = (String) params.get("password");
        createReader(username, password);
        String token = http.postForEntity("/api/public/login", Map.of("username", username, "password", password),
                String.class).getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        // Without a token the login interaction reports what is missing, instead of an error in this state
        return Map.of("token", Objects.toString(token, ""));
    }

    @State("the username belongs to another account")
    void usernameTaken(Map<String, Object> params) {
        createReader((String) params.get("username"), PASSWORD);
    }

    private void createReader(String username, String password) {
        removeAccount(username);
        CreateUserRequest request = new CreateUserRequest(username, "Ana Silva", password);
        request.setRole(Role.READER);
        userService.registerReader(request);
    }

    private void removeAccount(String username) {
        userRepository.findByUsername(username).ifPresent(userRepository::delete);
    }
}
