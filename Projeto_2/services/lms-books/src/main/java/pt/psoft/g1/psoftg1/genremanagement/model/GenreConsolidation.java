package pt.psoft.g1.psoftg1.genremanagement.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;

/**
 * RF1 Saga record kept by lms-books, the service that starts the consolidation and waits for lms-readers.
 * <p>
 * The catalogue is only changed when lms-readers confirms ({@link #complete}), so while the Saga is PENDING the
 * consolidation is invisible to catalogue queries and a failure or a timeout has nothing to undo in lms-books.
 * The id is generated in the backend and travels as sagaId / correlationId in every event.
 */
@Entity
@Table(name = "genre_consolidations",
        indexes = @Index(name = "idx_genre_consolidation_pending", columnList = "status, deadline"))
@Getter
public class GenreConsolidation {

    @Id
    @Column(name = "saga_id", nullable = false, updatable = false)
    private UUID sagaId;

    @Column(name = "source_genre", nullable = false, length = 100, updatable = false)
    private String sourceGenre;

    @Column(name = "target_genre", nullable = false, length = 100, updatable = false)
    private String targetGenre;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private GenreConsolidationStatus status;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "deadline", nullable = false, updatable = false)
    private Instant deadline;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "books_reclassified")
    private Integer booksReclassified;

    @Column(name = "readers_updated")
    private Integer readersUpdated;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Version
    private Long version;

    protected GenreConsolidation() {
        // for ORM only
    }

    public GenreConsolidation(UUID sagaId, String sourceGenre, String targetGenre, Instant requestedAt,
            Duration timeout) {
        this.sagaId = Objects.requireNonNull(sagaId, "sagaId must not be null");
        this.sourceGenre = requireName(sourceGenre, "sourceGenre");
        this.targetGenre = requireName(targetGenre, "targetGenre");
        if (this.sourceGenre.equalsIgnoreCase(this.targetGenre)) {
            throw new IllegalArgumentException("A genre cannot be consolidated into itself");
        }
        this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt must not be null");
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("The Saga timeout must be positive");
        }
        this.deadline = requestedAt.plus(timeout);
        this.status = GenreConsolidationStatus.PENDING;
    }

    public boolean isPending() {
        return status == GenreConsolidationStatus.PENDING;
    }

    /** True when the Saga is still waiting and its deadline has passed. */
    public boolean isOverdue(Instant now) {
        return isPending() && now.isAfter(deadline);
    }

    /** lms-readers confirmed and lms-books applied its own step. */
    public void complete(int booksReclassified, int readersUpdated, Instant now) {
        requirePending("complete");
        Objects.requireNonNull(now, "now must not be null");
        this.booksReclassified = Math.max(booksReclassified, 0);
        this.readersUpdated = Math.max(readersUpdated, 0);
        finish(GenreConsolidationStatus.COMPLETED, null, now);
    }

    /** lms-readers refused its step (it rolled back on its own), so there is nothing to compensate. */
    public void fail(String reason, Instant now) {
        requirePending("fail");
        finish(GenreConsolidationStatus.FAILED, reason == null || reason.isBlank() ? "Refused by lms-readers" : reason,
                now);
    }

    /** No reply before the deadline: lms-books gives up and asks lms-readers to undo its step. */
    public void cancel(String reason, Instant now) {
        requirePending("cancel");
        finish(GenreConsolidationStatus.CANCELLED, reason, now);
    }

    private void finish(GenreConsolidationStatus finalStatus, String reason, Instant now) {
        this.finishedAt = Objects.requireNonNull(now, "now must not be null");
        this.status = finalStatus;
        this.failureReason = truncate(reason);
    }

    private void requirePending(String action) {
        if (!isPending()) {
            throw new IllegalStateException("Cannot " + action + " a genre consolidation in state " + status);
        }
    }

    private static String requireName(String name, String field) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return name.trim();
    }

    private static String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= 500 ? reason : reason.substring(0, 500);
    }
}
