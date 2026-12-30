package CDC.consumer;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslResponse;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.accounts.AuthnUsersAccountClient;
import pt.psoft.g1.psoftg1.shared.model.Role;

import java.time.Duration;
import java.util.Map;

import static CDC.consumer.MessageContracts.LMS_AUTHNUSERS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.objectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Consumer-driven contract of lms-readers with the REST API of lms-authnusers, the only synchronous call between the
 * services (TM-06): register the account, resume a registration by logging in, and change the own account.
 * Each test drives the real {@link AuthnUsersAccountClient} against the Pact mock server, and the contract only asks for
 * what that client reads: the status, the token of the login and the reason of a 400.
 * lms-authnusers verifies it with the application running (UsersProducerFromPactBrokerCDCIT).
 * The interactions join the ones of {@link UsersEventsCDCDefinitionTest} in target/pacts/lms-readers-lms-authnusers.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_AUTHNUSERS, pactVersion = PactSpecVersion.V4)
class UsersAccountsCDCDefinitionTest {

    static final String REGISTER = "/api/public/register";
    static final String LOGIN = "/api/public/login";
    static final String OWN_ACCOUNT = "/api/users/me";

    // Provider states, implemented in UsersProducerFromPactBrokerCDCIT
    static final String NO_ACCOUNT = "there is no account with the username";
    static final String READER_ACCOUNT = "there is a reader account";
    static final String USERNAME_TAKEN = "the username belongs to another account";

    static final Map<String, String> JSON = Map.of("Content-Type", "application/json");
    static final String JWT_REGEX = "^[\\w-]+\\.[\\w-]+\\.[\\w-]+$";
    static final String TOKEN = "eyJhbGciOiJSUzI1NiJ9.eyJyb2xlcyI6IlJFQURFUiJ9.c2lnbmF0dXJl";

    static final String USERNAME = "pact.reader@mail.com";
    static final String TAKEN = "pact.taken@mail.com";
    static final String RENAMED = "pact.renamed@mail.com";
    static final String PASSWORD = "StrongPass1!";
    static final String NAME = "Ana Silva";

    // Registration

    @Pact(consumer = LMS_READERS)
    V4Pact registersReader(PactDslWithProvider builder) {
        return builder.given(NO_ACCOUNT, Map.of("username", USERNAME))
                .uponReceiving("a request to register a reader account")
                .method("POST").path(REGISTER).headers(JSON).body(registration(PASSWORD))
                .willRespondWith().successStatus()
                .toPact(V4Pact.class);
    }

    @Pact(consumer = LMS_READERS)
    V4Pact refusesInvalidPassword(PactDslWithProvider builder) {
        return builder.given(NO_ACCOUNT, Map.of("username", USERNAME))
                .uponReceiving("a request to register an account with an invalid password")
                .method("POST").path(REGISTER).headers(JSON).body(registration("weak"))
                .willRespondWith().status(400).headers(JSON)
                .body(new PactDslJsonBody().array("details").stringType("Given Password is not valid").closeArray())
                .toPact(V4Pact.class);
    }

    @Pact(consumer = LMS_READERS)
    V4Pact refusesTakenUsername(PactDslWithProvider builder) {
        return existingAccount(builder, "a request to register a username that already exists", PASSWORD)
                .status(409)
                .given(READER_ACCOUNT, Map.of("username", USERNAME, "password", PASSWORD))
                .uponReceiving("a login with the credentials of a reader account")
                .method("POST").path(LOGIN).headers(JSON).body(credentials(PASSWORD))
                .willRespondWith().successStatus()
                .matchHeader("Authorization", JWT_REGEX, TOKEN)
                .toPact(V4Pact.class);
    }

    @Pact(consumer = LMS_READERS)
    V4Pact refusesWrongPassword(PactDslWithProvider builder) {
        return existingAccount(builder, "a request to register an existing username with another password",
                "OtherPass2!")
                .status(409)
                .given(READER_ACCOUNT, Map.of("username", USERNAME, "password", PASSWORD))
                .uponReceiving("a login with the wrong password")
                .method("POST").path(LOGIN).headers(JSON).body(credentials("OtherPass2!"))
                .willRespondWith().status(401)
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "registersReader")
    void registersTheAccountOfTheReader(MockServer server) {
        assertThatCode(() -> client(server).registerReader(USERNAME, PASSWORD, NAME)).doesNotThrowAnyException();
    }

    @Test
    @PactTestFor(pactMethod = "refusesInvalidPassword")
    void keepsTheReasonOfAnInvalidRegistration(MockServer server) {
        assertThatThrownBy(() -> client(server).registerReader(USERNAME, "weak", NAME))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Given Password is not valid");
    }

    @Test
    @PactTestFor(pactMethod = "refusesTakenUsername")
    void resumesTheRegistrationWhenTheAccountIsItsOwn(MockServer server) {
        assertThatCode(() -> client(server).registerReader(USERNAME, PASSWORD, NAME)).doesNotThrowAnyException();
    }

    @Test
    @PactTestFor(pactMethod = "refusesWrongPassword")
    void refusesTheUsernameOfSomeoneElse(MockServer server) {
        assertThatThrownBy(() -> client(server).registerReader(USERNAME, "OtherPass2!", NAME))
                .isInstanceOf(ConflictException.class);
    }

    // Change of the own account, with the token of the user

    @Pact(consumer = LMS_READERS)
    V4Pact changesOwnAccount(PactDslWithProvider builder) {
        return builder.given(NO_ACCOUNT, Map.of("username", RENAMED))
                .given(READER_ACCOUNT, Map.of("username", USERNAME, "password", PASSWORD))
                .uponReceiving("a request to change the own account")
                .method("PATCH").path(OWN_ACCOUNT).headers(JSON)
                .headerFromProviderState("Authorization", "Bearer ${token}", "Bearer " + TOKEN)
                .body(new PactDslJsonBody().stringType("username", RENAMED).stringType("password", "OtherPass2!")
                        .stringType("name", "Ana Maria Silva"))
                .willRespondWith().successStatus()
                .toPact(V4Pact.class);
    }

    @Pact(consumer = LMS_READERS)
    V4Pact refusesChangeToTakenUsername(PactDslWithProvider builder) {
        return builder.given(USERNAME_TAKEN, Map.of("username", TAKEN))
                .given(READER_ACCOUNT, Map.of("username", USERNAME, "password", PASSWORD))
                .uponReceiving("a request to change the own username to one that is taken")
                .method("PATCH").path(OWN_ACCOUNT).headers(JSON)
                .headerFromProviderState("Authorization", "Bearer ${token}", "Bearer " + TOKEN)
                .body(new PactDslJsonBody().stringType("username", TAKEN))
                .willRespondWith().status(409)
                .toPact(V4Pact.class);
    }

    @Pact(consumer = LMS_READERS)
    V4Pact refusesInvalidToken(PactDslWithProvider builder) {
        return builder.uponReceiving("a request to change the own account with an invalid token")
                .method("PATCH").path(OWN_ACCOUNT).headers(JSON)
                .matchHeader("Authorization", "^Bearer .+$", "Bearer " + TOKEN)
                .body(new PactDslJsonBody().stringType("name", "Ana Maria Silva"))
                .willRespondWith().status(401)
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "changesOwnAccount")
    void changesTheOwnAccount(MockServer server) {
        assertThatCode(() -> client(server).updateOwnAccount(TOKEN, RENAMED, "OtherPass2!", "Ana Maria Silva"))
                .doesNotThrowAnyException();
    }

    @Test
    @PactTestFor(pactMethod = "refusesChangeToTakenUsername")
    void reportsTheConflictOfATakenUsername(MockServer server) {
        assertThatThrownBy(() -> client(server).updateOwnAccount(TOKEN, TAKEN, null, null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @PactTestFor(pactMethod = "refusesInvalidToken")
    void deniesTheChangeWithAnInvalidToken(MockServer server) {
        assertThatThrownBy(() -> client(server).updateOwnAccount(TOKEN, null, null, "Ana Maria Silva"))
                .isInstanceOf(AccessDeniedException.class);
    }

    private static PactDslResponse existingAccount(PactDslWithProvider builder,
            String description, String password) {
        return builder.given(READER_ACCOUNT, Map.of("username", USERNAME, "password", PASSWORD))
                .uponReceiving(description)
                .method("POST").path(REGISTER).headers(JSON).body(registration(password))
                .willRespondWith();
    }

    /** The role is fixed: the public registration only opens reader accounts. */
    private static PactDslJsonBody registration(String password) {
        return new PactDslJsonBody().stringType("username", USERNAME).stringType("password", password)
                .stringType("name", NAME).stringValue("role", Role.READER);
    }

    private static PactDslJsonBody credentials(String password) {
        return new PactDslJsonBody().stringType("username", USERNAME).stringType("password", password);
    }

    private static AuthnUsersAccountClient client(MockServer server) {
        JwtDecoder decoder = token -> {
            assertThat(token).isEqualTo(TOKEN);
            return Jwt.withTokenValue(token).header("alg", "RS256").claim("roles", Role.READER).build();
        };
        return new AuthnUsersAccountClient(server.getUrl(), Duration.ofSeconds(10), Duration.ofSeconds(10), decoder,
                objectMapper());
    }
}
