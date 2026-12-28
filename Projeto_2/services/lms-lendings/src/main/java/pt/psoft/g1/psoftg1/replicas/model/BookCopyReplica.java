package pt.psoft.g1.psoftg1.replicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Local copy of a book copy of lms-books (BookCopyAdded / BookCopyStatusChanged).
 *
 * <p>lms-lendings is the source of truth for "is this copy lent?" (its own active lendings); from lms-books it only
 * needs to know that the copy exists and whether it is LOST. A copy is never offered for a lending while LOST.
 */
@Entity
@Table(name = "book_copy_replicas", indexes = @Index(name = "ix_copy_replicas_isbn", columnList = "isbn"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookCopyReplica {

    public static final String LOST = "LOST";

    @Id
    @Column(name = "copy_id", length = 64)
    private String copyId;

    @Column(nullable = false, length = 13)
    private String isbn;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "source_version", nullable = false)
    private long sourceVersion = -1;

    public BookCopyReplica(String copyId, String isbn) {
        if (copyId == null || copyId.isBlank() || isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("copyId and isbn are required");
        }
        this.copyId = copyId;
        this.isbn = isbn;
    }

    public boolean apply(String status, long version) {
        if (version <= sourceVersion) {
            return false;
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Copy " + copyId + " event without status");
        }
        this.status = status;
        this.sourceVersion = version;
        return true;
    }

    public boolean isLost() {
        return LOST.equals(status);
    }
}
