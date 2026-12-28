package pt.psoft.g1.psoftg1.lendingmanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

/**
 * A lending of one copy of a book to one reader (aggregate root of lms-lendings).
 *
 * <p>The reader, the book and the copy are referenced by their business keys (readerNumber, isbn, copyId): they live in
 * lms-readers and lms-books (Database-per-Service). The title and genre are copied when the lending starts, so the
 * lending and its history stay readable without asking lms-books, and later changes to the book do not rewrite the
 * history.
 *
 * <p>Every rule that depends on the current date receives it as a parameter, so the rules are deterministic in tests.
 */
@Entity
@Table(name = "lendings", indexes = {
        @Index(name = "ix_lendings_reader", columnList = "reader_number"),
        @Index(name = "ix_lendings_copy", columnList = "copy_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lending {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter(AccessLevel.NONE)
    private Long pk;

    @Column(name = "lending_number", nullable = false, unique = true, length = 32)
    private String lendingNumber;

    @Column(name = "reader_number", nullable = false, length = 32)
    private String readerNumber;

    @Column(nullable = false, length = 13)
    private String isbn;

    @Column(name = "copy_id", nullable = false, length = 64)
    private String copyId;

    @Column(name = "book_title", nullable = false, length = 256)
    private String bookTitle;

    @Column(length = 128)
    private String genre;

    @Column(name = "start_date", nullable = false, updatable = false)
    private LocalDate startDate;

    @Column(name = "limit_date", nullable = false)
    private LocalDate limitDate;

    @Column(name = "returned_date")
    private LocalDate returnedDate;

    @Column(length = 1024)
    private String commentary;

    @Column(name = "fine_per_day_cents", nullable = false)
    private int fineValuePerDayInCents;

    @Column(name = "renewal_count", nullable = false)
    private int renewalCount;

    /** Policy that granted the lending (Standard or Adaptive), kept for the history and the evaluation. */
    @Column(name = "policy_name", nullable = false, length = 32)
    private String policyName;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private LendingOutcome outcome;

    /** Days between start and return, kept when the lending is returned (average duration, P1 API). */
    @Column(name = "duration_in_days")
    private Integer durationInDays;

    /** The reader was told once that the lending is overdue (LendingOverdue). */
    @Column(name = "overdue_notified", nullable = false)
    private boolean overdueNotified;

    /** RF3: Saga that reported the copy as lost. Kept after the lending closes as LOST, for the history. */
    @Column(name = "loss_saga_id")
    private UUID lossSagaId;

    /** Day the copy was reported lost, set only when the Saga completes. */
    @Column(name = "lost_date")
    private LocalDate lostDate;

    @Version
    private long version;

    public static Lending start(LendingNumber number, String readerNumber, String isbn, String copyId,
            String bookTitle, String genre, LocalDate today, int lendingPeriodInDays, int fineValuePerDayInCents,
            String policyName) {
        if (number == null || today == null) {
            throw new IllegalArgumentException("Lending number and start date are required");
        }
        if (lendingPeriodInDays <= 0) {
            throw new IllegalArgumentException("Lending period must be greater than 0");
        }
        if (fineValuePerDayInCents < 0) {
            throw new IllegalArgumentException("Fine per day cannot be negative");
        }
        Lending lending = new Lending();
        lending.lendingNumber = number.toString();
        lending.readerNumber = requireText(readerNumber, "readerNumber");
        lending.isbn = requireText(isbn, "isbn");
        lending.copyId = requireText(copyId, "copyId");
        lending.bookTitle = requireText(bookTitle, "bookTitle");
        lending.genre = genre;
        lending.startDate = today;
        lending.limitDate = today.plusDays(lendingPeriodInDays);
        lending.fineValuePerDayInCents = fineValuePerDayInCents;
        lending.renewalCount = 0;
        lending.policyName = requireText(policyName, "policyName");
        return lending;
    }

    public boolean isActive() {
        return outcome == null;
    }

    /** A loss was reported and its Saga has not ended: the lending cannot be returned, renewed or reported again. */
    public boolean isLossPending() {
        return isActive() && lossSagaId != null;
    }

    /** Days past the limit date: until today while active, until the return or loss date once ended. */
    public int getDaysDelayed(LocalDate today) {
        LocalDate end = today;
        if (returnedDate != null) {
            end = returnedDate;
        } else if (lostDate != null) {
            end = lostDate;
        }
        return Math.max((int) ChronoUnit.DAYS.between(limitDate, end), 0);
    }

    public boolean isOverdue(LocalDate today) {
        return isActive() && getDaysDelayed(today) > 0;
    }

    public Optional<Integer> getDaysUntilReturn(LocalDate today) {
        if (!isActive()) {
            return Optional.empty();
        }
        int days = (int) ChronoUnit.DAYS.between(today, limitDate);
        return days >= 0 ? Optional.of(days) : Optional.empty();
    }

    public Optional<Integer> getDaysOverdue(LocalDate today) {
        int days = getDaysDelayed(today);
        return days > 0 ? Optional.of(days) : Optional.empty();
    }

    public Optional<Integer> getFineValueInCents(LocalDate today) {
        int days = getDaysDelayed(today);
        return days > 0 ? Optional.of(days * fineValuePerDayInCents) : Optional.empty();
    }

    /** Returned without delay counts as on time for the selection of the lending policy (section 4.2.2). */
    public boolean wasReturnedOnTime() {
        return outcome == LendingOutcome.RETURNED && getDaysDelayed(returnedDate) == 0;
    }

    public void markReturned(long desiredVersion, String commentary, LocalDate today) {
        if (!isActive()) {
            throw new IllegalArgumentException("Lending " + lendingNumber + " has already ended (" + outcome + ")");
        }
        refuseWhileLossPending();
        checkVersion(desiredVersion);
        if (commentary != null) {
            this.commentary = commentary;
        }
        this.returnedDate = today;
        this.durationInDays = (int) ChronoUnit.DAYS.between(startDate, today);
        this.outcome = LendingOutcome.RETURNED;
    }

    /** Extends the limit date. The lending policy decides beforehand whether the renewal is allowed and its length. */
    public void renew(int renewalPeriodInDays, long desiredVersion, LocalDate today) {
        if (!isActive()) {
            throw new LendingForbiddenException("Cannot renew a lending that has already ended");
        }
        refuseWhileLossPending();
        if (isOverdue(today)) {
            throw new LendingForbiddenException("An overdue lending cannot be renewed");
        }
        if (renewalPeriodInDays <= 0) {
            throw new IllegalArgumentException("Renewal period must be greater than 0");
        }
        checkVersion(desiredVersion);
        this.limitDate = this.limitDate.plusDays(renewalPeriodInDays);
        this.renewalCount++;
    }

    public void markOverdueNotified() {
        this.overdueNotified = true;
    }

    /** RF3, first step: the lending stays active until lms-books and lms-readers confirm. */
    public void reportLoss(UUID sagaId) {
        if (sagaId == null) {
            throw new IllegalArgumentException("sagaId is required");
        }
        if (!isActive()) {
            throw new ConflictException("Lending " + lendingNumber + " has already ended (" + outcome + ")");
        }
        refuseWhileLossPending();
        this.lossSagaId = sagaId;
    }

    /** RF3, last step: the reader, book and copy of the lending are kept as they were. */
    public void closeAsLost(UUID sagaId, LocalDate lostDate) {
        if (!isLossPending() || !lossSagaId.equals(sagaId)) {
            throw new IllegalStateException("Lending " + lendingNumber + " is not waiting for Saga " + sagaId);
        }
        if (lostDate == null) {
            throw new IllegalArgumentException("lostDate is required");
        }
        this.lostDate = lostDate;
        this.outcome = LendingOutcome.LOST;
    }

    /** RF3 compensation: the lending goes on as before. Only the Saga that reported the loss can undo it. */
    public boolean releaseLoss(UUID sagaId) {
        if (!isLossPending() || !lossSagaId.equals(sagaId)) {
            return false;
        }
        this.lossSagaId = null;
        return true;
    }

    private void refuseWhileLossPending() {
        if (isLossPending()) {
            throw new ConflictException("Lending " + lendingNumber + " has a reported loss still being processed ("
                    + lossSagaId + ")");
        }
    }

    private void checkVersion(long desiredVersion) {
        if (this.version != desiredVersion) {
            throw new ConflictException("Lending " + lendingNumber + " was modified by another request (version "
                    + this.version + ", expected " + desiredVersion + ")");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
