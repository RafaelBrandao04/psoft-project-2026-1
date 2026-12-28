package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Local read model of a lending, fed by the lms-lendings events (CQRS, TM-05). lms-lendings owns the lending; this copy
 * only answers the P1 queries under /api/readers. Events may arrive in any order, so each one fills in only what it
 * knows and a lending is visible to the queries once its LendingCreated has arrived (startDate not null).
 */
@Entity
@Table(name = "reader_lendings", indexes = {
        @Index(name = "idx_reader_lendings_reader_isbn", columnList = "reader_number, isbn"),
        @Index(name = "idx_reader_lendings_genre_start", columnList = "genre, start_date") })
@Getter
public class ReaderLending {

    @Id
    @Column(name = "lending_number", nullable = false, updatable = false)
    private String lendingNumber;

    @Column(name = "reader_number", nullable = false, updatable = false)
    private String readerNumber;

    @Column(name = "book_title")
    private String bookTitle;

    @Column(name = "isbn")
    private String isbn;

    @Column(name = "genre")
    private String genre;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "limit_date")
    private LocalDate limitDate;

    @Column(name = "returned_date")
    private LocalDate returnedDate;

    /** RF3: when the copy was reported lost; null again if the Saga that reported it is cancelled. */
    @Column(name = "lost_date")
    private LocalDate lostDate;

    @Column(name = "loss_saga_id")
    private UUID lossSagaId;

    @Column(name = "fine_per_day_in_cents")
    private Integer finePerDayInCents;

    protected ReaderLending() {
        // for ORM only
    }

    public ReaderLending(String lendingNumber, String readerNumber) {
        this.lendingNumber = lendingNumber;
        this.readerNumber = readerNumber;
    }

    public void registerCreation(String title, String bookIsbn, String bookGenre, LocalDate start, LocalDate limit,
            Integer finePerDay) {
        this.bookTitle = title;
        this.isbn = bookIsbn;
        this.genre = bookGenre;
        this.startDate = start;
        extendLimitTo(limit);
        if (finePerDay != null) {
            this.finePerDayInCents = finePerDay;
        }
    }

    /** Renewals only extend the limit date, so the latest date wins whatever the order of the events. */
    public void extendLimitTo(LocalDate limit) {
        if (limit != null && (this.limitDate == null || limit.isAfter(this.limitDate))) {
            this.limitDate = limit;
        }
    }

    public void registerReturn(LocalDate returned) {
        this.returnedDate = returned;
    }

    /** RF3: the lending ends on this date, so the delay and the fine stop growing, as in lms-lendings. */
    public void registerLoss(UUID sagaId, LocalDate lost) {
        this.lossSagaId = sagaId;
        this.lostDate = lost;
    }

    /** RF3 compensation: the lending goes on as before. */
    public void revertLoss() {
        this.lossSagaId = null;
        this.lostDate = null;
    }

    /** The daily fine is optional in LendingCreated: it can also be worked out from a fine that was already charged. */
    public void learnDailyFine(int fineInCents, int days) {
        if (this.finePerDayInCents == null && fineInCents > 0 && days > 0) {
            this.finePerDayInCents = fineInCents / days;
        }
    }

    public void changeGenre(String newGenre) {
        this.genre = newGenre;
    }

    public boolean isReturned() {
        return returnedDate != null;
    }

    /** As in P1: null once returned or past the limit date; also null for a lost copy. */
    public Integer daysUntilReturn(LocalDate today) {
        if (isReturned() || lostDate != null || limitDate == null || today.isAfter(limitDate)) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(today, limitDate);
    }

    /** As in P1: null when there is no delay; an ended lending keeps the delay it had on its return or loss date. */
    public Integer daysOverdue(LocalDate today) {
        LocalDate end = today;
        if (isReturned()) {
            end = returnedDate;
        } else if (lostDate != null) {
            end = lostDate;
        }
        if (limitDate == null || !end.isAfter(limitDate)) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(limitDate, end);
    }

    public Integer fineValueInCents(LocalDate today) {
        Integer days = daysOverdue(today);
        return days == null || finePerDayInCents == null ? null : Integer.valueOf(days * finePerDayInCents);
    }
}
