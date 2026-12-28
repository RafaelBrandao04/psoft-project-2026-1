package pt.psoft.g1.psoftg1.catalogquery.services;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;

/**
 * The new feature under the beta (ISSUE-22 / #51): books related to a book. A book that shares an author scores 2
 * per shared author, one of the same genre scores 1; ties by title. Read only, from the read model, with the indexes
 * that already exist (authors.authorNumber, genre).
 */
@Service
@RequiredArgsConstructor
public class RelatedBooksService {

    public static final int DEFAULT_LIMIT = 5;
    public static final int MAX_LIMIT = 20;
    /** Books read to rank: bounded, so a large genre does not turn one request into a scan of the catalogue. */
    static final int CANDIDATES = 100;

    private final MongoTemplate mongo;
    private final CatalogQueryService queryService;

    public record RelatedBook(BookDocument book, int score, List<String> reasons) {
    }

    public List<RelatedBook> related(String isbn, Integer limit) {
        int effective = limit == null ? DEFAULT_LIMIT : limit;
        if (effective < 1 || effective > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
        }
        BookDocument book = queryService.findBook(isbn);
        Set<Long> authors = book.getAuthors().stream().map(BookDocument.AuthorRef::getAuthorNumber)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        List<Criteria> any = new ArrayList<>();
        if (!authors.isEmpty()) {
            any.add(where("authors.authorNumber").in(authors));
        }
        if (book.getGenre() != null) {
            any.add(where("genre").is(book.getGenre()));
        }
        if (any.isEmpty()) {
            return List.of();
        }
        Query candidates = new Query(new Criteria().andOperator(where("_id").ne(isbn),
                new Criteria().orOperator(any))).with(Sort.by("title")).limit(CANDIDATES);

        return mongo.find(candidates, BookDocument.class).stream()
                .map(candidate -> rank(book, authors, candidate))
                .sorted(Comparator.comparingInt(RelatedBook::score).reversed()
                        .thenComparing(r -> r.book().getTitle(), Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(effective)
                .toList();
    }

    private static RelatedBook rank(BookDocument book, Set<Long> authors, BookDocument candidate) {
        List<String> reasons = new ArrayList<>();
        int score = 0;
        for (BookDocument.AuthorRef author : candidate.getAuthors()) {
            if (author.getAuthorNumber() != null && authors.contains(author.getAuthorNumber())) {
                score += 2;
                reasons.add("same author: " + author.getName());
            }
        }
        if (book.getGenre() != null && book.getGenre().equals(candidate.getGenre())) {
            score += 1;
            reasons.add("same genre: " + candidate.getGenre());
        }
        return new RelatedBook(candidate, score, reasons);
    }
}
