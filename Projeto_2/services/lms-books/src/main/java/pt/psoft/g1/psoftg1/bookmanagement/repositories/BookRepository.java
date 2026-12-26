package pt.psoft.g1.psoftg1.bookmanagement.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.services.BookCountDTO;
import pt.psoft.g1.psoftg1.bookmanagement.services.SearchBooksQuery;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 *
 */
public interface BookRepository {

    List<Book> findByGenre(@Param("genre") String genre);

    List<Book> findByTitle(@Param("title") String title);

    List<Book> findByAuthorName(@Param("authorName") String authorName);

    Optional<Book> findByIsbn(@Param("isbn") String isbn);

    /** Same as findByIsbn, holding a write lock until the end of the transaction. */
    Optional<Book> findByIsbnForUpdate(String isbn);

    /** ISBNs of the books of one genre (RF1, to publish the change of each reclassified book). */
    List<String> findIsbnsByGenre(Genre genre);

    /** Every book, for a full republication of the catalogue to the read model. */
    List<Book> findAll();

//    Page<BookCountDTO> findTop5BooksLent(@Param("oneYearAgo") LocalDate oneYearAgo, Pageable pageable);

    List<Book> findBooksByAuthorNumber(Long authorNumber);

    List<Book> searchBooks(pt.psoft.g1.psoftg1.shared.services.Page page, SearchBooksQuery query);

    Book save(Book book);

    /** Moves every book of one genre to another and bumps their version (RF1). Returns the number of books. */
    int reassignGenre(Genre source, Genre target);

    void delete(Book book);
}
