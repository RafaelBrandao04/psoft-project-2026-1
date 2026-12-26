package pt.psoft.g1.psoftg1.bookmanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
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
import pt.psoft.g1.psoftg1.shared.services.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Command side of the books. Each change and its catalogue event commit in one local transaction (Outbox, TM-04);
 * the supplied direct publication to the broker and the replica synchronisation through anonymous queues (B6) are
 * gone: the command replicas share one database and the query side is fed by the events.
 */
@Service
@RequiredArgsConstructor
@PropertySource({ "classpath:config/library.properties" })
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final AuthorRepository authorRepository;
    private final PhotoRepository photoRepository;
    private final CatalogEventPublisher eventPublisher;
    private final BookInfoProvider bookInfoProvider;

    @Value("${suggestionsLimitPerGenre}")
    private long suggestionsLimitPerGenre;

    @Override
    @Transactional
    public Book create(CreateBookRequest request, String isbn) {
        if (bookRepository.findByIsbn(isbn).isPresent()) {
            throw new ConflictException("Book with ISBN " + isbn + " already exists");
        }
        enrichRequestFromExternalSourcesIfNeeded(request, isbn);

        List<Author> authors = getAuthors(request.getAuthors() != null ? request.getAuthors() : List.of());
        final Genre genre = genreRepository.findByString(String.valueOf(request.getGenre()))
                .orElseThrow(() -> new NotFoundException("Genre not found"));

        Book savedBook = bookRepository.save(new Book(isbn, request.getTitle(), request.getDescription(), genre,
                authors, request.getPhotoURI()));
        eventPublisher.bookCreated(savedBook);
        return savedBook;
    }

    @Override
    @Transactional
    public Book update(UpdateBookRequest request, Long currentVersion) {
        var book = findByIsbn(request.getIsbn());

        MultipartFile photo = request.getPhoto();
        String photoURI = request.getPhotoURI();
        if (photo == null && photoURI != null || photo != null && photoURI == null) {
            photoURI = null;
        }

        Genre genreObj = null;
        if (request.getGenre() != null) {
            genreObj = genreRepository.findByString(request.getGenre())
                    .orElseThrow(() -> new NotFoundException("Genre not found"));
        }
        List<Author> authors = request.getAuthors() != null ? getAuthors(request.getAuthors()) : null;

        book.applyPatch(currentVersion, request.getTitle(), request.getDescription(), photoURI, genreObj, authors);
        Book updatedBook = bookRepository.save(book);
        eventPublisher.bookUpdated(updatedBook);
        return updatedBook;
    }

    @Override
    @Transactional
    public Book removeBookPhoto(String isbn, long desiredVersion) {
        Book book = this.findByIsbn(isbn);
        if (book.getPhoto() == null) {
            throw new NotFoundException("Book did not have a photo assigned to it.");
        }
        String photoFile = book.getPhoto().getPhotoFile();

        book.removePhoto(desiredVersion);
        Book updatedBook = bookRepository.save(book);
        photoRepository.deleteByPhotoFile(photoFile);
        // The supplied code sent BOOK_DELETED here; the book still exists, so it is an update.
        eventPublisher.bookUpdated(updatedBook);
        return updatedBook;
    }

    @Override
    public List<Book> findByGenre(String genre) {
        return this.bookRepository.findByGenre(genre);
    }

    @Override
    public List<Book> findByTitle(String title) {
        return bookRepository.findByTitle(title);
    }

    @Override
    public List<Book> findByAuthorName(String authorName) {
        return bookRepository.findByAuthorName(authorName + "%");
    }

    @Override
    public Book findByIsbn(String isbn) {
        return this.bookRepository.findByIsbn(isbn).orElseThrow(() -> new NotFoundException(Book.class, isbn));
    }

    @Override
    public List<Book> searchBooks(Page page, SearchBooksQuery query) {
        if (page == null) {
            page = new Page(1, 10);
        }
        if (query == null) {
            query = new SearchBooksQuery("", "", "");
        }
        return bookRepository.searchBooks(page, query);
    }

    @Override
    public Optional<BookDetailsDTO> findExternalBookInfo(String isbn) {
        if (bookInfoProvider == null) {
            return Optional.empty();
        }
        return bookInfoProvider.findBookByIsbn(isbn);
    }

    /** P1 behaviour: fields left empty in the request are filled from the external sources, when they know the ISBN. */
    private void enrichRequestFromExternalSourcesIfNeeded(CreateBookRequest request, String isbn) {
        if (request == null || bookInfoProvider == null || !needsExternalEnrichment(request)) {
            return;
        }
        Optional<BookDetailsDTO> externalOpt = bookInfoProvider.findBookByIsbn(isbn);
        if (externalOpt.isEmpty()) {
            return;
        }
        BookDetailsDTO external = externalOpt.get();
        if (isBlank(request.getTitle()) && external.getTitle() != null) {
            request.setTitle(external.getTitle());
        }
        if (isBlank(request.getDescription()) && external.getDescription() != null) {
            request.setDescription(external.getDescription());
        }
        if (isBlank(request.getGenre()) && external.getGenre() != null) {
            request.setGenre(external.getGenre());
        }
        if ((request.getAuthors() == null || request.getAuthors().isEmpty()) && !external.getAuthors().isEmpty()) {
            List<Long> resolvedAuthorIds = new ArrayList<>();
            for (String authorName : external.getAuthors()) {
                List<Author> matched = authorRepository.searchByNameName(authorName);
                if (matched != null && !matched.isEmpty()) {
                    resolvedAuthorIds.add(matched.get(0).getAuthorNumber());
                }
            }
            if (!resolvedAuthorIds.isEmpty()) {
                request.setAuthors(resolvedAuthorIds);
            }
        }
    }

    private static boolean needsExternalEnrichment(CreateBookRequest request) {
        return isBlank(request.getTitle())
                || isBlank(request.getDescription())
                || isBlank(request.getGenre())
                || request.getAuthors() == null
                || request.getAuthors().isEmpty();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private List<Author> getAuthors(List<Long> authorNumbers) {
        List<Author> authors = new ArrayList<>();
        for (Long authorNumber : authorNumbers) {
            authorRepository.findByAuthorNumber(authorNumber).ifPresent(authors::add);
        }
        return authors;
    }
}
