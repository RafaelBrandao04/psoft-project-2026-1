package pt.psoft.g1.psoftg1.catalogquery.api;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.authormanagement.api.AuthorCoAuthorBooksView;
import pt.psoft.g1.psoftg1.authormanagement.api.AuthorView;
import pt.psoft.g1.psoftg1.authormanagement.api.CoAuthorView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookShortView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookView;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.CopyDocument;
import pt.psoft.g1.psoftg1.inventorymanagement.api.BookCopyView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds the same representations, with the same {@code _links}, that the supplied service built from the JPA
 * entities: the query side answers exactly what clients of the monolith already read. The links use the request's
 * host, which behind the gateway comes from the X-Forwarded headers ({@code server.forward-headers-strategy}).
 */
@Component
public class CatalogViewMapper {

    public BookView toBookView(BookDocument book) {
        BookView view = new BookView();
        view.setIsbn(book.getIsbn());
        view.setTitle(book.getTitle());
        view.setGenre(book.getGenre());
        view.setDescription(book.getDescription());
        view.setAuthors(book.getAuthors().stream().map(BookDocument.AuthorRef::getName).toList());
        Map<String, Object> links = new HashMap<>();
        links.put("self", url("/api/books/" + book.getIsbn()));
        links.put("authors", book.getAuthors().stream()
                .map(author -> Map.of("href", url("/api/authors/" + author.getAuthorNumber())))
                .toList());
        links.put("photo", url("/api/books/" + book.getIsbn() + "/photo"));
        view.set_links(links);
        return view;
    }

    public List<BookView> toBookView(List<BookDocument> books) {
        return books.stream().map(this::toBookView).toList();
    }

    public AuthorView toAuthorView(AuthorDocument author) {
        AuthorView view = new AuthorView();
        view.setAuthorNumber(author.getAuthorNumber());
        view.setName(author.getName());
        view.setBio(author.getBio());
        // The supplied mapper wrote Photo.toString() here; the read model has the file, so the client gets its URL.
        view.setPhoto(author.getPhoto() == null ? null : photoUrl(author));
        view.set_links(authorLinks(author));
        return view;
    }

    public List<AuthorView> toAuthorView(List<AuthorDocument> authors) {
        return authors.stream().map(this::toAuthorView).toList();
    }

    public AuthorCoAuthorBooksView toAuthorCoAuthorBooksView(AuthorDocument author,
            Map<AuthorDocument, List<BookDocument>> coAuthors) {
        List<CoAuthorView> coAuthorViews = coAuthors.entrySet().stream()
                .map(entry -> new CoAuthorView(entry.getKey().getName(), authorLinks(entry.getKey()),
                        entry.getValue().stream().map(this::toBookShortView).toList()))
                .toList();
        return new AuthorCoAuthorBooksView(toAuthorView(author), coAuthorViews);
    }

    public BookCopyView toCopyView(CopyDocument copy) {
        return new BookCopyView(copy.getCopyId(), copy.getIsbn(), copy.getStatus(), copy.getLendingNumber(), Map.of(
                "self", url("/api/books/" + copy.getIsbn() + "/copies/" + copy.getCopyId()),
                "book", url("/api/books/" + copy.getIsbn())));
    }

    private BookShortView toBookShortView(BookDocument book) {
        BookShortView view = new BookShortView();
        view.setIsbn(book.getIsbn());
        view.setTitle(book.getTitle());
        view.set_links(url("/api/books/" + book.getIsbn()));
        return view;
    }

    private Map<String, Object> authorLinks(AuthorDocument author) {
        Map<String, Object> links = new HashMap<>();
        links.put("author", url("/api/authors/" + author.getAuthorNumber()));
        links.put("photo", photoUrl(author));
        links.put("booksByAuthor", url("/api/authors/" + author.getAuthorNumber() + "/books"));
        return links;
    }

    private static String photoUrl(AuthorDocument author) {
        return url("/api/authors/" + author.getAuthorNumber() + "/photo");
    }

    private static String url(String path) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(Objects.requireNonNull(path)).toUriString();
    }
}
