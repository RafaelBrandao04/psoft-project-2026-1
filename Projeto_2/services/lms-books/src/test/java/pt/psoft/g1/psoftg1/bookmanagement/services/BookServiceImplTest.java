package pt.psoft.g1.psoftg1.bookmanagement.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.repositories.AuthorRepository;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.repositories.PhotoRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The command side of the books: every change publishes its catalogue event, and the bibliographic sources of P1
 * complete a creation request only when it misses data (#35).
 */
@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    private static final String ISBN = "9780132350884";

    @Mock
    private BookRepository bookRepository;
    @Mock
    private GenreRepository genreRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private PhotoRepository photoRepository;
    @Mock
    private CatalogEventPublisher eventPublisher;
    @Mock
    private BookInfoProvider bookInfoProvider;
    @InjectMocks
    private BookServiceImpl bookService;

    @Test
    void aCompleteRequestCreatesTheBookPublishesItAndDoesNotCallTheExternalSources() {
        CreateBookRequest request = request("Clean Code", "Craftsmanship", "Software", List.of(1L, 99L));
        Author author = new Author("Robert Martin", "Bio", null);
        when(bookRepository.findByIsbn(ISBN)).thenReturn(Optional.empty());
        when(authorRepository.findByAuthorNumber(1L)).thenReturn(Optional.of(author));
        when(authorRepository.findByAuthorNumber(99L)).thenReturn(Optional.empty());
        when(genreRepository.findByString("Software")).thenReturn(Optional.of(new Genre("Software")));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book book = bookService.create(request, ISBN);

        assertThat(book.getTitle().toString()).isEqualTo("Clean Code");
        assertThat(book.getAuthors()).containsExactly(author);
        verify(eventPublisher).bookCreated(book);
        verifyNoInteractions(bookInfoProvider);
    }

    @Test
    void anExistingIsbnOrUnknownGenreIsRefusedAndNothingIsPublished() {
        when(bookRepository.findByIsbn(ISBN)).thenReturn(Optional.of(new Book(ISBN, "T", null, new Genre("G"),
                List.of(new Author("A", "B", null)), null)));
        assertThatThrownBy(() -> bookService.create(new CreateBookRequest(), ISBN))
                .isInstanceOf(ConflictException.class);

        when(bookRepository.findByIsbn("9782826012092")).thenReturn(Optional.empty());
        when(genreRepository.findByString("Inexistente")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookService.create(request("T", "D", "Inexistente", List.of()), "9782826012092"))
                .isInstanceOf(NotFoundException.class).hasMessage("Genre not found");
        verify(eventPublisher, never()).bookCreated(any());
    }

    @Test
    void missingDataIsCompletedFromTheBibliographicSources() {
        CreateBookRequest request = request(null, null, null, null);
        Author author = new Author("Uncle Bob", "Bio", null);
        when(bookRepository.findByIsbn(ISBN)).thenReturn(Optional.empty());
        when(bookInfoProvider.findBookByIsbn(ISBN)).thenReturn(Optional.of(new BookDetailsDTO(ISBN,
                "Clean Code (externo)", "Descrição externa", List.of("Uncle Bob", "Desconhecido"), "Software",
                "Prentice Hall", "2008", null, "googlebooks")));
        when(authorRepository.searchByNameName("Uncle Bob")).thenReturn(List.of(author));
        when(authorRepository.searchByNameName("Desconhecido")).thenReturn(List.of());
        when(authorRepository.findByAuthorNumber(any())).thenReturn(Optional.of(author));
        when(genreRepository.findByString("Software")).thenReturn(Optional.of(new Genre("Software")));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book book = bookService.create(request, ISBN);

        assertThat(book.getTitle().toString()).isEqualTo("Clean Code (externo)");
        assertThat(book.getDescription()).isEqualTo("Descrição externa");
        assertThat(book.getGenre().toString()).isEqualTo("Software");
        assertThat(book.getAuthors()).containsExactly(author);
        verify(eventPublisher).bookCreated(book);
    }

    @Test
    void anUpdatePublishesTheNewState() {
        Book book = new Book(ISBN, "Antigo", null, new Genre("Software"), List.of(new Author("A", "B", null)), null);
        when(bookRepository.findByIsbn(ISBN)).thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);
        UpdateBookRequest request = new UpdateBookRequest();
        request.setIsbn(ISBN);
        request.setTitle("Novo");

        bookService.update(request, null);

        assertThat(book.getTitle().toString()).isEqualTo("Novo");
        verify(eventPublisher).bookUpdated(book);
    }

    @Test
    void theExternalInformationIsReadFromTheProvider() {
        BookDetailsDTO details = new BookDetailsDTO(ISBN, "T", null, List.of(), null, null, null, null, "crossref");
        when(bookInfoProvider.findBookByIsbn(ISBN)).thenReturn(Optional.of(details));
        assertThat(bookService.findExternalBookInfo(ISBN)).contains(details);
    }

    private static CreateBookRequest request(String title, String description, String genre, List<Long> authors) {
        CreateBookRequest request = new CreateBookRequest();
        request.setTitle(title);
        request.setDescription(description);
        request.setGenre(genre);
        request.setAuthors(authors);
        return request;
    }
}
