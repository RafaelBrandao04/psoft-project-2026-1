package pt.psoft.g1.psoftg1.inventorymanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A physical copy of a book, owned by the catalogue/inventory (lms-books). Its business key {@code copyId} is generated
 * here, not by the database, so it can travel in events (Saga rule #9).
 * <p>
 * The copy keeps the lending and the RF3 Saga that declared it lost, so the association between reader, loan and lost
 * book is preserved, and a compensation only reverts the loss made by the same Saga.
 */
@Entity
@Table(name = "book_copy", uniqueConstraints = @UniqueConstraint(name = "uc_book_copy_id", columnNames = "copy_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookCopy {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Getter(AccessLevel.NONE)
    private Long pk;

    @Version
    private Long version;

    @Column(name = "copy_id", nullable = false, length = 40)
    private String copyId;

    @Column(nullable = false, length = 17)
    private String isbn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BookCopyStatus status;

    /** Lending the copy is (or was, when lost) associated with; null when not known. */
    @Column(name = "lending_number", length = 32)
    private String lendingNumber;

    /** When that lending started, in lms-lendings: tells which of two lendings is the latest. */
    @Column(name = "lent_at")
    private Instant lentAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_before_loss", length = 16)
    private BookCopyStatus statusBeforeLoss;

    @Column(name = "loss_saga_id")
    private UUID lossSagaId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public BookCopy(String isbn, int sequence) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("A copy needs the ISBN of its book");
        }
        if (sequence < 1) {
            throw new IllegalArgumentException("Copy sequence must be positive");
        }
        this.isbn = isbn;
        this.copyId = copyIdOf(isbn, sequence);
        this.status = BookCopyStatus.AVAILABLE;
        this.updatedAt = Instant.now();
    }

    /** Same format as the events catalogue: {@code COPY-<isbn>-<nn>}. */
    public static String copyIdOf(String isbn, int sequence) {
        return String.format("COPY-%s-%02d", isbn, sequence);
    }

    /**
     * A lending started with this copy. The events may arrive in another order: lms-lendings only lends a copy again
     * after it was returned, so a later lending means that the return of the current one is still on its way.
     *
     * @return false when nothing changes: same lending (redelivery) or one that started before the current one
     * @throws ConflictException when the copy is lost
     */
    public boolean lend(String lending, Instant startedAt) {
        if (status == BookCopyStatus.LOST) {
            throw new ConflictException("Copy " + copyId + " is lost and cannot be lent");
        }
        if (status == BookCopyStatus.LENT && (Objects.equals(lendingNumber, lending) || !isAfterCurrent(startedAt))) {
            return false;
        }
        status = BookCopyStatus.LENT;
        lendingNumber = lending;
        lentAt = startedAt;
        updatedAt = Instant.now();
        return true;
    }

    /** The lending ended. Returns false when the copy was not lent in that lending (nothing to change). */
    public boolean giveBack(String lending) {
        if (status != BookCopyStatus.LENT || !Objects.equals(lendingNumber, lending)) {
            return false;
        }
        status = BookCopyStatus.AVAILABLE;
        lendingNumber = null;
        lentAt = null;
        updatedAt = Instant.now();
        return true;
    }

    /** Without the start of the current lending (rows of previous versions), the one that arrives is the latest. */
    private boolean isAfterCurrent(Instant startedAt) {
        return lentAt == null || startedAt != null && startedAt.isAfter(lentAt);
    }

    /**
     * RF3: the copy was lost in the given lending. Returns false when the same Saga already marked it (redelivery).
     *
     * @throws ConflictException when another Saga lost it, or it is lent in a different lending
     */
    public boolean markLost(UUID sagaId, String lending) {
        Objects.requireNonNull(sagaId, "sagaId");
        if (status == BookCopyStatus.LOST) {
            if (sagaId.equals(lossSagaId)) {
                return false;
            }
            throw new ConflictException("COPY_ALREADY_LOST");
        }
        if (status == BookCopyStatus.LENT && lendingNumber != null && lending != null
                && !lendingNumber.equals(lending)) {
            throw new ConflictException("COPY_LENT_IN_ANOTHER_LENDING");
        }
        statusBeforeLoss = status;
        status = BookCopyStatus.LOST;
        lossSagaId = sagaId;
        if (lending != null) {
            lendingNumber = lending;
        }
        updatedAt = Instant.now();
        return true;
    }

    /** RF3 compensation: only the Saga that marked the copy as lost can revert it. Returns whether it changed. */
    public boolean revertLoss(UUID sagaId) {
        if (status != BookCopyStatus.LOST || sagaId == null || !sagaId.equals(lossSagaId)) {
            return false;
        }
        status = statusBeforeLoss != null ? statusBeforeLoss : BookCopyStatus.AVAILABLE;
        statusBeforeLoss = null;
        lossSagaId = null;
        updatedAt = Instant.now();
        return true;
    }
}
