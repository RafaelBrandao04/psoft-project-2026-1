package pt.psoft.g1.psoftg1.exceptions;

/** A service this one depends on did not answer: the request was valid and can be repeated later (HTTP 503). */
public class ServiceUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
