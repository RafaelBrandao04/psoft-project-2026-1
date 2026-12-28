package pt.psoft.g1.psoftg1.lendingmanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * RF3 Saga record: a lost copy reported on an active lending. lms-lendings starts the Saga, lms-books (copy lost) and
 * lms-readers (reader blocked) work in parallel, and this record is where both replies meet (fan-in).
 *
 * <p>It keeps the lending, reader, book and copy by their business keys and is never deleted, so the association
 * between them survives whatever happens later in the other services.
 */
@Entity
@Table(name = "book_copy_losses", indexes = {
        @Index(name = "ix_book_copy_losses_pending", columnList = "status, deadline"),
        @Index(name = "ix_book_copy_losses_lending", columnList = "lending_number")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookCopyLoss {

    static final int MAX_REASON_LENGTH = 500;

    @Id
    @Column(name = "saga_id", nullable = false, updatable = false)
    private UUID sagaId;

    @Column(name = "lending_number", nullable = false, updatable = false, length = 32)
    private String lendingNumber;

    @Column(name = "reader_number", nullable = false, updatable = false, length = 32)
    private String readerNumber;

    @Column(nullable = false, updatable = false, length = 13)
    private String isbn;

    @Column(name = "copy_id", nullable = false, updatable = false, length = 64)
    private String copyId;

    /** Day the loss was reported: the fine of the lending stops growing here, not when the Saga ends. */
    @Column(name = "reported_date", nullable = false, updatable = false)
    private LocalDate reportedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookCopyLossStatus status;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(nullable = false, updatable = false)
    private Instant deadline;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "copy_marked_lost", nullable = false)
    private boolean copyMarkedLost;

    /** When lms-readers blocked the reader (occurredAt of its reply); null until it confirms. */
    @Column(name = "reader_blocked_at")
    private Instant readerBlockedAt;

    @Column(name = "failure_reason", length = MAX_REASON_LENGTH)
    private String failureReason;

    @Version
    private long version;

    public static BookCopyLoss report(UUID sagaId, Lending lending, LocalDate reportedDate, Instant now,
            Duration timeout) {
        if (sagaId == null || lending == null || reportedDate == null || now == null) {
            throw new IllegalArgumentException("sagaId, lending, reportedDate and now are required");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("The Saga timeout must be positive");
        }
        BookCopyLoss loss = new BookCopyLoss();
        loss.sagaId = sagaId;
        loss.lendingNumber = lending.getLendingNumber();
        loss.readerNumber = lending.getReaderNumber();
        loss.isbn = lending.getIsbn();
        loss.copyId = lending.getCopyId();
        loss.reportedDate = reportedDate;
        loss.requestedAt = now;
        loss.deadline = now.plus(timeout);
        loss.status = BookCopyLossStatus.PENDING;
        return loss;
    }

    public boolean isPending() {
        return status == BookCopyLossStatus.PENDING;
    }

    /** The Saga gave up: a confirmation that arrives now must be compensated. */
    public boolean isUndone() {
        return status == BookCopyLossStatus.FAILED || status == BookCopyLossStatus.CANCELLED;
    }

    public boolean isReaderBlocked() {
        return readerBlockedAt != null;
    }

    public void confirmCopyMarkedLost() {
        requirePending("confirm the copy of");
        this.copyMarkedLost = true;
    }

    public void confirmReaderBlocked(Instant blockedAt) {
        requirePending("confirm the reader of");
        if (blockedAt == null) {
            throw new IllegalArgumentException("blockedAt is required");
        }
        this.readerBlockedAt = blockedAt;
    }

    /** Fan-in: true once both participants confirmed, in any order. */
    public boolean isConfirmedByAll() {
        return copyMarkedLost && isReaderBlocked();
    }

    public void complete(Instant now) {
        requirePending("complete");
        if (!isConfirmedByAll()) {
            throw new IllegalStateException("Loss " + sagaId + " still waits for a participant");
        }
        finish(BookCopyLossStatus.COMPLETED, null, now);
    }

    public void fail(String reason, Instant now) {
        requirePending("fail");
        finish(BookCopyLossStatus.FAILED, reason, now);
    }

    public void cancel(String reason, Instant now) {
        requirePending("cancel");
        finish(BookCopyLossStatus.CANCELLED, reason, now);
    }

    private void finish(BookCopyLossStatus finalStatus, String reason, Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("now is required");
        }
        this.status = finalStatus;
        this.finishedAt = now;
        this.failureReason = reason == null || reason.length() <= MAX_REASON_LENGTH ? reason
                : reason.substring(0, MAX_REASON_LENGTH);
    }

    private void requirePending(String action) {
        if (!isPending()) {
            throw new IllegalStateException("Cannot " + action + " a loss in state " + status);
        }
    }
}
