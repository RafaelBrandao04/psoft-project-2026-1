package pt.psoft.g1.psoftg1.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.CannotCreateTransactionException;

import pt.psoft.g1.psoftg1.exceptions.GlobalExceptionHandler.ApiCallError;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void anUnreachableReadModelIsATemporaryUnavailabilityAndNotAServerError() {
        ResponseEntity<ApiCallError<String>> response = handler.handleDataStoreUnavailable(
                new MockHttpServletRequest("GET", "/api/books/9782826012092"),
                new DataAccessResourceFailureException("Timed out after 30000 ms while waiting for a server"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("10");
        assertThat(response.getBody().getMessage()).isEqualTo("Service Unavailable");
        // the driver message (host names, timeouts) stays in the log, not in the response
        assertThat(response.getBody().getDetails()).singleElement().asString()
                .doesNotContain("30000").contains("temporarily unavailable");
    }

    @Test
    void anUnreachableCommandDatabaseIsAlsoATemporaryUnavailability() {
        ResponseEntity<ApiCallError<String>> response = handler.handleDataStoreUnavailable(
                new MockHttpServletRequest("PUT", "/api/books/9782826012092"),
                new CannotCreateTransactionException("Could not open JPA EntityManager for transaction"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("10");
    }
}
