package pt.psoft.g1.psoftg1.genremanagement.api;

import java.time.Instant;
import java.util.UUID;

import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;

/** State of an RF1 Saga, returned by the Process API and by its status resource. */
public record GenreConsolidationView(
        UUID sagaId,
        String sourceGenre,
        String targetGenre,
        String status,
        Instant requestedAt,
        Instant deadline,
        Instant finishedAt,
        Integer booksReclassified,
        Integer readersUpdated,
        String failureReason) {

    public static GenreConsolidationView of(GenreConsolidation saga) {
        return new GenreConsolidationView(
                saga.getSagaId(),
                saga.getSourceGenre(),
                saga.getTargetGenre(),
                saga.getStatus().name(),
                saga.getRequestedAt(),
                saga.getDeadline(),
                saga.getFinishedAt(),
                saga.getBooksReclassified(),
                saga.getReadersUpdated(),
                saga.getFailureReason());
    }
}
