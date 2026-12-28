package pt.psoft.g1.psoftg1.readermanagement.api;

import io.swagger.v3.oas.annotations.media.Schema;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga;

import java.time.Instant;
import java.util.UUID;

/**
 * Status representation returned by the RF2 Process API (202 Accepted and polling GET).
 */
@Schema(description = "State of a reader membership closure Saga (RF2)")
public record ReaderClosureView(
        UUID sagaId,
        String readerNumber,
        String username,
        String status,
        boolean loansVerified,
        boolean accountDisabled,
        Instant requestedAt,
        Instant deadline,
        Instant finishedAt,
        String failureReason
) {
    public static ReaderClosureView of(ReaderClosureSaga saga) {
        return new ReaderClosureView(
                saga.getSagaId(),
                saga.getReaderNumber(),
                saga.getUsername(),
                saga.getStatus().name(),
                saga.isLoansVerified(),
                saga.isAccountDisabled(),
                saga.getRequestedAt(),
                saga.getDeadline(),
                saga.getFinishedAt(),
                saga.getFailureReason()
        );
    }
}
