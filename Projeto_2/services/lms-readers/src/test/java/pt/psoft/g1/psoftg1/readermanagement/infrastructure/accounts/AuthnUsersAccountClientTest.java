package pt.psoft.g1.psoftg1.readermanagement.infrastructure.accounts;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.ServiceUnavailableException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthnUsersAccountClientTest {

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private AuthnUsersAccountClient client;
    private String roles = "READER";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        // Long enough for a busy build machine: only the slow answer test needs a short timeout
        client = clientWithReadTimeout(Duration.ofSeconds(10));
    }

    private AuthnUsersAccountClient clientWithReadTimeout(Duration readTimeout) {
        JwtDecoder decoder = token -> Jwt.withTokenValue(token).header("alg", "none").claim("roles", roles).build();
        return new AuthnUsersAccountClient(
                "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort(),
                Duration.ofSeconds(10), readTimeout, decoder, new ObjectMapper());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void registersTheReaderRoleOnly() {
        respond("/api/public/register", 200, "{}");
        client.registerReader("a@mail.com", "StrongPass1!", "Ana");
        assertEquals(1, requests.size());
        assertTrue(requests.get(0).startsWith("POST /api/public/register null"));
        assertTrue(requests.get(0).contains("\"role\":\"READER\""));
    }

    @Test
    void existingAccountIsResumedOnlyWithItsOwnPasswordAndReaderRole() {
        respond("/api/public/register", 409, "{\"message\":\"Conflict\",\"details\":[{\"error\":\"exists\"}]}");
        respond("/api/public/login", 200, "{}");
        assertDoesNotThrow(() -> client.registerReader("a@mail.com", "StrongPass1!", "Ana"));

        roles = "LIBRARIAN";
        assertThrows(ConflictException.class, () -> client.registerReader("a@mail.com", "StrongPass1!", "Ana"));

        server.removeContext("/api/public/login");
        respond("/api/public/login", 401, "");
        assertThrows(ConflictException.class, () -> client.registerReader("a@mail.com", "WrongPass1!", "Ana"));
    }

    @Test
    void invalidDataKeepsTheReasonGivenByTheAccountsService() {
        respond("/api/public/register", 400, "{\"message\":\"Bad Request\",\"details\":[\"Given Password is not valid\"]}");
        assertEquals("Given Password is not valid", assertThrows(IllegalArgumentException.class,
                () -> client.registerReader("a@mail.com", "weak", "Ana")).getMessage());
    }

    @Test
    void updateSendsOnlyTheChangedFieldsWithTheUserToken() {
        respond("/api/users/me", 200, "{}");
        client.updateOwnAccount("user-token", "new@mail.com", null, null);
        assertTrue(requests.get(0).startsWith("PATCH /api/users/me Bearer user-token"));
        assertFalse(requests.get(0).contains("password"));

        server.removeContext("/api/users/me");
        respond("/api/users/me", 403, "");
        assertThrows(AccessDeniedException.class, () -> client.updateOwnAccount("t", "n@mail.com", null, null));
    }

    @Test
    void errorsSlowAnswersAndRefusedConnectionsBecomeServiceUnavailable() {
        respond("/api/public/register", 500, "boom");
        assertThrows(ServiceUnavailableException.class, () -> client.registerReader("a@mail.com", "p", "Ana"));

        server.createContext("/api/users/me", exchange -> {
            try {
                Thread.sleep(1_500);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        AuthnUsersAccountClient impatient = clientWithReadTimeout(Duration.ofMillis(300));
        assertThrows(ServiceUnavailableException.class,
                () -> impatient.updateOwnAccount("t", "n@mail.com", null, null));

        server.stop(0);
        assertThrows(ServiceUnavailableException.class, () -> client.registerReader("a@mail.com", "p", "Ana"));
    }

    @Test
    void invalidHostNameStopsTheStartup() {
        assertThrows(IllegalStateException.class, () -> new AuthnUsersAccountClient("http://users_in_lms_network:8080",
                Duration.ofSeconds(1), Duration.ofSeconds(1), token -> null, new ObjectMapper()));
    }

    private void respond(String path, int status, String body) {
        server.createContext(path, exchange -> {
            requests.add(exchange.getRequestMethod() + " " + path + " "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Authorization", "signed-token");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
