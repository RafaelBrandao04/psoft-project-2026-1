package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * RF2 Saga record kept by lms-readers, the service that starts the reader membership closure and waits for
 * lms-lendings and lms-authnusers (fan-out / fan-in choreography, ISSUE-09).
 * <p>
 * The reader stays in PENDING_CLOSURE until both lms-lendings verifies zero active loans and lms-authnusers
 * disables the login account. The id is generated in the backend and travels as sagaId / correlationId in every event.
 */
@Entity
@Table(name = "reader_closure_sagas",
        indexes = {
                @Index(name = "idx_reader_closure_pending", columnList = "status, deadline"),
                @Index(name = "idx_reader_closure_reader", columnList = "reader_number, status")
        })
@Getter
public class ReaderClosureSaga {

    @Id
    @Column(name = "saga_id", nullable = false, updatable = false)
    private UUID sagaId;

    @Column(name = "reader_number", nullable = false, length = 32, updatable = false)
    private String readerNumber;

    @Column(name = "username", nullable = false, updatable = false)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReaderClosureSagaStatus status;

    @Column(name = "loans_verified", nullable = false)
    private boolean loansVerified;

    @Column(name = "account_disabled", nullable = false)
    private boolean accountDisabled;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "deadline", nullable = false, updatable = false)
    private Instant deadline;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Version
    private Long version;

    protected ReaderClosureSaga() {
        // for ORM only
    }

    public ReaderClosureSaga(UUID sagaId, String readerNumber, String username, Instant requestedAt,
            Duration timeout) {
        this.sagaId = Objects.requireNonNull(sagaId, "sagaId must not be null");
        this.readerNumber = requireText(readerNumber, "readerNumber");
        this.username = requireText(username, "username");
        this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt must not be null");
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("The Saga timeout must be positive");
        }
        this.deadline = requestedAt.plus(timeout);
        this.status = ReaderClosureSagaStatus.PENDING;
        this.loansVerified = false;
        this.accountDisabled = false;
    }

    public boolean isPending() {
        return status == ReaderClosureSagaStatus.PENDING;
    }

    /** True when the Saga is still waiting and its deadline has passed. */
    public boolean isOverdue(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return isPending() && now.isAfter(deadline);
    }

    public void markLoansVerified() {
        requirePending("mark loans verified on");
        this.loansVerified = true;
    }

    public void markAccountDisabled() {
        requirePending("mark account disabled on");
        this.accountDisabled = true;
    }

    public boolean isReadyToComplete() {
        return isPending() && loansVerified && accountDisabled;
    }

    /** Both participants confirmed: fan-in completed. */
    public void complete(Instant now) {
        if (!isReadyToComplete()) {
            throw new IllegalStateException(
                    "Cannot complete reader closure saga in state " + status
                            + " (loansVerified=" + loansVerified + ", accountDisabled=" + accountDisabled + ")");
        }
        finish(ReaderClosureSagaStatus.COMPLETED, null, now);
    }

    /** lms-lendings found active loans: business rejection without compensation. */
    public void reject(String reason, Instant now) {
        requirePending("reject");
        finish(ReaderClosureSagaStatus.REJECTED, defaultIfBlank(reason, "Reader has active loans"), now);
    }

    /** lms-authnusers failed to disable the account: triggers compensation for lms-lendings. */
    public void fail(String reason, Instant now) {
        requirePending("fail");
        finish(ReaderClosureSagaStatus.FAILED, defaultIfBlank(reason, "Failed in participant service"), now);
    }

    /** Deadline passed before both participants confirmed: triggers compensation. */
    public void cancel(String reason, Instant now) {
        requirePending("cancel");
        finish(ReaderClosureSagaStatus.CANCELLED, defaultIfBlank(reason, "SAGA_TIMEOUT"), now);
    }

    private void finish(ReaderClosureSagaStatus finalStatus, String reason, Instant now) {
        this.finishedAt = Objects.requireNonNull(now, "now must not be null");
        this.status = finalStatus;
        this.failureReason = truncate(reason);
    }

    private void requirePending(String action) {
        if (!isPending()) {
            throw new IllegalStateException("Cannot " + action + " a reader closure saga in state " + status);
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String defaultIfBlank(String reason, String fallback) {
        return reason == null || reason.isBlank() ? fallback : reason.trim();
    }

    private static String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= 500 ? reason : reason.substring(0, 500);
    }
}
