package pt.psoft.g1.psoftg1.readermanagement.infrastructure.accounts;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.ServiceUnavailableException;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.shared.model.Role;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** HTTP adapter of ReaderAccountClient, with short timeouts and no automatic retry. */
@Component
public class AuthnUsersAccountClient implements ReaderAccountClient {

    private static final Logger log = LoggerFactory.getLogger(AuthnUsersAccountClient.class);

    private final RestClient restClient;
    private final JwtDecoder jwtDecoder;
    private final ObjectMapper objectMapper;

    @Autowired
    public AuthnUsersAccountClient(
            @Value("${lms.authnusers.base-url}") String baseUrl,
            @Value("${lms.authnusers.connect-timeout:1s}") Duration connectTimeout,
            @Value("${lms.authnusers.read-timeout:3s}") Duration readTimeout,
            JwtDecoder jwtDecoder,
            ObjectMapper objectMapper) {
        if (URI.create(baseUrl).getHost() == null) {
            throw new IllegalStateException("lms.authnusers.base-url has no valid host: " + baseUrl);
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.jwtDecoder = jwtDecoder;
        this.objectMapper = objectMapper;
    }

    @Override
    public void registerReader(String username, String password, String fullName) {
        Response response = call(HttpMethod.POST, "/api/public/register", null,
                Map.of("username", username, "password", password, "name", fullName, "role", Role.READER));
        if (response.status().value() == HttpStatus.CONFLICT.value()) {
            if (!opensReaderAccount(username, password)) {
                throw new ConflictException("Username already exists: " + username);
            }
            log.info("[ACCOUNTS] Account already existed with the same credentials: resuming the registration");
            return;
        }
        requireSuccess(response);
    }

    @Override
    public void updateOwnAccount(String accessToken, String username, String password, String fullName) {
        Map<String, String> changes = new LinkedHashMap<>();
        putIfPresent(changes, "username", username);
        putIfPresent(changes, "password", password);
        putIfPresent(changes, "name", fullName);
        requireSuccess(call(HttpMethod.PATCH, "/api/users/me", accessToken, changes));
    }

    private boolean opensReaderAccount(String username, String password) {
        Response login = call(HttpMethod.POST, "/api/public/login", null,
                Map.of("username", username, "password", password));
        if (login.status().is5xxServerError()) {
            throw unavailable(null);
        }
        if (!login.status().is2xxSuccessful() || login.token() == null) {
            return false;
        }
        try {
            String roles = jwtDecoder.decode(login.token()).getClaimAsString("roles");
            return roles != null && Arrays.asList(roles.split(" ")).contains(Role.READER);
        } catch (JwtException ex) {
            return false;
        }
    }

    private void requireSuccess(Response response) {
        HttpStatusCode status = response.status();
        if (status.is2xxSuccessful()) {
            return;
        }
        if (status.is5xxServerError()) {
            throw unavailable(null);
        }
        String reason = reasonOf(response.body());
        if (status.value() == HttpStatus.CONFLICT.value()) {
            throw new ConflictException(reason);
        }
        if (status.value() == HttpStatus.UNAUTHORIZED.value() || status.value() == HttpStatus.FORBIDDEN.value()) {
            throw new AccessDeniedException(reason);
        }
        throw new IllegalArgumentException(reason);
    }

    private Response call(HttpMethod method, String path, String accessToken, Object body) {
        try {
            return restClient.method(method)
                    .uri(path)
                    .headers(headers -> {
                        if (accessToken != null) {
                            headers.setBearerAuth(accessToken);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> new Response(response.getStatusCode(),
                            response.getHeaders().getFirst(HttpHeaders.AUTHORIZATION),
                            new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8)));
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    private ServiceUnavailableException unavailable(Exception cause) {
        return new ServiceUnavailableException("The accounts service is temporarily unavailable. Try again later.",
                cause);
    }

    private String reasonOf(String body) {
        try {
            JsonNode details = objectMapper.readTree(body).path("details");
            if (details.isArray() && !details.isEmpty() && details.get(0).isTextual()) {
                return details.get(0).asText();
            }
        } catch (IOException ex) {
            log.debug("[ACCOUNTS] Response body is not JSON");
        }
        return "The accounts service rejected the data";
    }

    private static void putIfPresent(Map<String, String> target, String key, String value) {
        if (value != null) {
            target.put(key, value);
        }
    }

    private record Response(HttpStatusCode status, String token, String body) {
    }
}
