package pt.psoft.g1.psoftg1.replicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Local copy of a book of lms-books (BOOK_CREATED / BOOK_UPDATED): only what a lending needs. Each event carries the
 * aggregate version of the command side; an event is applied only if it is newer, so repeated and out-of-order
 * deliveries are harmless (same rule as the read model of lms-books).
 */
@Entity
@Table(name = "book_replicas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookReplica {

    @Id
    @Column(length = 13)
    private String isbn;

    @Column(nullable = false, length = 256)
    private String title;

    @Column(length = 128)
    private String genre;

    @Column(name = "source_version", nullable = false)
    private long sourceVersion = -1;

    public BookReplica(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("isbn is required");
        }
        this.isbn = isbn;
    }

    public boolean apply(String title, String genre, long version) {
        if (version <= sourceVersion) {
            return false;
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Book " + isbn + " event without title");
        }
        this.title = title;
        this.genre = genre;
        this.sourceVersion = version;
        return true;
    }
}
