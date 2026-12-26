package pt.psoft.g1.psoftg1.bookmanagement.services;

import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.shared.services.Page;

import java.util.List;
import java.util.Optional;

/**
 * Command side of the books (CQRS, TM-01). Reads for clients are served by the query side; the finders here are
 * used by the command flows themselves (e.g. photos, external lookups).
 */
public interface BookService {

    Book create(CreateBookRequest request, String isbn);

    Book findByIsbn(String isbn);

    Book update(UpdateBookRequest request, Long currentVersion);

    List<Book> findByGenre(String genre);

    List<Book> findByTitle(String title);

    List<Book> findByAuthorName(String authorName);

    Book removeBookPhoto(String isbn, long desiredVersion);

    List<Book> searchBooks(Page page, SearchBooksQuery query);

    /** Bibliographic data of an ISBN from the external sources configured at setup time (P1). */
    Optional<BookDetailsDTO> findExternalBookInfo(String isbn);
}
