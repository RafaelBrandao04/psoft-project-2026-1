package pt.psoft.g1.psoftg1.catalogquery.services;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.CopyDocument;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.services.Page;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import static org.springframework.data.mongodb.core.query.Criteria.where;

/**
 * Reads of the catalogue over the read model. Same semantics as the JPA queries of the supplied service (and of P1),
 * so moving these routes from the monolith to the query side changes nothing for the clients (Strangler Fig, TM-03):
 * <ul>
 * <li>{@code GET /api/books}: title or genre contain the text, or an author name starts with it (OR), by title;</li>
 * <li>{@code POST /api/books/search}: every given field is a prefix (AND), by title, paginated from page 1;</li>
 * <li>authors by name: prefix.</li>
 * </ul>
 * The texts are quoted before they become regular expressions: a client cannot inject a pattern.
 */
@Service
@RequiredArgsConstructor
public class CatalogQueryService {

    private static final Sort BY_TITLE = Sort.by("title");
    private static final String REGEX_METACHARACTERS = "\\^$.|?*+()[]{}/";

    private final MongoTemplate mongo;

    public BookDocument findBook(String isbn) {
        BookDocument book = mongo.findById(isbn, BookDocument.class);
        if (book == null) {
            throw new NotFoundException("Book not found: " + isbn);
        }
        return book;
    }

    public List<BookDocument> findBooks(String title, String genre, String authorName) {
        List<Criteria> any = new ArrayList<>();
        if (title != null) {
            any.add(where("title").regex(contains(title)));
        }
        if (genre != null) {
            any.add(where("genre").regex(contains(genre)));
        }
        if (authorName != null) {
            any.add(where("authors.name").regex(startsWith(authorName)));
        }
        List<BookDocument> books = any.isEmpty() ? List.of()
                : mongo.find(new Query(new Criteria().orOperator(any)).with(BY_TITLE), BookDocument.class);
        if (books.isEmpty()) {
            throw new NotFoundException("No books found with the provided criteria");
        }
        return books;
    }

    public List<BookDocument> searchBooks(Page page, String title, String genre, String authorName) {
        Page effective = page != null ? page : new Page();
        List<Criteria> all = new ArrayList<>();
        if (StringUtils.hasText(title)) {
            all.add(where("title").regex(startsWith(title)));
        }
        if (StringUtils.hasText(genre)) {
            all.add(where("genre").regex(startsWith(genre)));
        }
        if (StringUtils.hasText(authorName)) {
            all.add(where("authors.name").regex(startsWith(authorName)));
        }
        Query query = all.isEmpty() ? new Query() : new Query(new Criteria().andOperator(all));
        query.with(BY_TITLE).skip((long) (effective.getNumber() - 1) * effective.getLimit())
                .limit(effective.getLimit());
        return mongo.find(query, BookDocument.class);
    }

    public AuthorDocument findAuthor(Long authorNumber) {
        AuthorDocument author = mongo.findById(authorNumber, AuthorDocument.class);
        if (author == null) {
            throw new NotFoundException(Author.class, authorNumber);
        }
        return author;
    }

    public List<AuthorDocument> findAuthorsByName(String name) {
        return mongo.find(Query.query(where("name").regex(startsWith(name))).with(Sort.by("name")),
                AuthorDocument.class);
    }

    public List<BookDocument> findBooksOfAuthor(Long authorNumber) {
        findAuthor(authorNumber);
        return booksOf(authorNumber);
    }

    /** The other authors of the books of this author, each once, with all of their books. */
    public Map<AuthorDocument, List<BookDocument>> findCoAuthors(Long authorNumber) {
        findAuthor(authorNumber);
        List<Long> coAuthorNumbers = booksOf(authorNumber).stream()
                .flatMap(book -> book.getAuthors().stream())
                .map(BookDocument.AuthorRef::getAuthorNumber)
                .filter(Objects::nonNull)
                .filter(n -> !n.equals(authorNumber))
                .distinct()
                .toList();
        Map<AuthorDocument, List<BookDocument>> result = new LinkedHashMap<>();
        for (AuthorDocument coAuthor : authorsByNumber(coAuthorNumbers)) {
            result.put(coAuthor, booksOf(coAuthor.getAuthorNumber()));
        }
        return result;
    }

    public List<CopyDocument> findCopies(String isbn) {
        findBook(isbn);
        return mongo.find(Query.query(where("isbn").is(isbn)).with(Sort.by("_id")), CopyDocument.class);
    }

    public CopyDocument findCopy(String isbn, String copyId) {
        CopyDocument copy = mongo.findById(copyId, CopyDocument.class);
        if (copy == null || !isbn.equals(copy.getIsbn())) {
            throw new NotFoundException("Book copy not found: " + copyId);
        }
        return copy;
    }

    private List<BookDocument> booksOf(Long authorNumber) {
        return mongo.find(Query.query(where("authors.authorNumber").is(authorNumber)).with(BY_TITLE),
                BookDocument.class);
    }

    private List<AuthorDocument> authorsByNumber(Collection<Long> numbers) {
        if (numbers.isEmpty()) {
            return List.of();
        }
        return mongo.find(Query.query(where("_id").in(numbers)).with(Sort.by("name")), AuthorDocument.class);
    }

    private static Pattern contains(String text) {
        return Pattern.compile(literal(text));
    }

    /** An anchored literal prefix, so MongoDB can use the index on the field. */
    private static Pattern startsWith(String text) {
        return Pattern.compile("^" + literal(text));
    }

    private static String literal(String text) {
        StringBuilder escaped = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (REGEX_METACHARACTERS.indexOf(c) >= 0) {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        return escaped.toString();
    }
}
