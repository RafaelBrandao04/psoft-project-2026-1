package pt.psoft.g1.psoftg1.exceptions;

/** A lending or renewal refused by the lending rules. Answered with 403, as in the P1 monolith. */
public class LendingForbiddenException extends RuntimeException {

    public LendingForbiddenException(String message) {
        super(message);
    }
}
