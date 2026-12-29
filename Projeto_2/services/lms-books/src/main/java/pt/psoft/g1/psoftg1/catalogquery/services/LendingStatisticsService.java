package pt.psoft.g1.psoftg1.catalogquery.services;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.LendingFactDocument;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.services.Page;

/**
 * The statistics of P1 (top 5, averages per genre and per month), with the same rules, answered by the query side
 * instead of joins over the transactional tables of the monolith (B2). MongoDB groups the lendings by book and month;
 * genre, title and authors come from the book documents, so a genre consolidated by RF1 counts under its new name.
 */
@Service
public class LendingStatisticsService {

    static final int TOP = 5;

    private final MongoTemplate mongo;
    private final Clock clock;

    public record BookCount(BookDocument book, long lendings) {
    }

    public record AuthorCount(String name, long lendings) {
    }

    public record GenreValue(String genre, Number value) {
    }

    public record GenreMonth(int year, int month, List<GenreValue> values) {
    }

    /** Lendings of one book started in one month; {@code days} adds the durations of the returned ones. */
    private record BookMonth(String isbn, String month, long lendings, long returned, long days) {
    }

    private record Totals(long lendings, long returned, long days) {

        Totals plus(Totals other) {
            return new Totals(lendings + other.lendings, returned + other.returned, days + other.days);
        }
    }

    @Autowired
    public LendingStatisticsService(MongoTemplate mongo) {
        this(mongo, Clock.systemDefaultZone());
    }

    LendingStatisticsService(MongoTemplate mongo, Clock clock) {
        this.mongo = mongo;
        this.clock = clock;
    }

    /** The 5 books with most lendings started in the last year. */
    public List<BookCount> topBooks() {
        LocalDate today = LocalDate.now(clock);
        Map<String, Long> lendings = countByBook(lendings(today.minusYears(1).plusDays(1), today));
        Map<String, BookDocument> books = booksOf(lendings.keySet());
        return lendings.entrySet().stream()
                .filter(entry -> books.containsKey(entry.getKey()))
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP)
                .map(entry -> new BookCount(books.get(entry.getKey()), entry.getValue()))
                .toList();
    }

    /** The 5 authors with most lendings ever. */
    public List<AuthorCount> topAuthors() {
        Map<String, Long> lendings = countByBook(lendings(null, null));
        Map<Long, AuthorCount> byAuthor = new HashMap<>();
        booksOf(lendings.keySet()).values().forEach(book -> book.getAuthors().forEach(author -> byAuthor.merge(
                author.getAuthorNumber(), new AuthorCount(author.getName(), lendings.get(book.getIsbn())),
                (a, b) -> new AuthorCount(a.name(), a.lendings() + b.lendings()))));
        return byAuthor.values().stream()
                .sorted(Comparator.comparingLong(AuthorCount::lendings).reversed()
                        .thenComparing(AuthorCount::name, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(TOP)
                .toList();
    }

    /** The 5 genres with most books. */
    public List<GenreValue> topGenresByBooks() {
        List<Document> pipeline = List.of(
                new Document("$match", new Document("genre", new Document("$ne", null))),
                new Document("$group", new Document("_id", "$genre").append("books", new Document("$sum", 1L))),
                new Document("$sort", new Document("books", -1).append("_id", 1)),
                new Document("$limit", TOP));
        return aggregate(BookDocument.class, pipeline,
                row -> new GenreValue(row.getString("_id"), number(row, "books")));
    }

    /** Average days between the start and the return of the lendings of a book; null when none was returned. */
    public Double averageDuration(String isbn) {
        List<Document> pipeline = List.of(
                new Document("$match", new Document("isbn", isbn)),
                new Document("$group", new Document("_id", null).append("average",
                        new Document("$avg", duration()))));
        List<Document> rows = aggregate(LendingFactDocument.class, pipeline, Function.identity());
        return rows.isEmpty() ? null : rows.get(0).getDouble("average");
    }

    /** Lendings per genre and month in the last 12 months. */
    public List<GenreMonth> lendingsPerMonthLastYear() {
        LocalDate today = LocalDate.now(clock);
        return perMonth(lendings(today.minusMonths(12), today), Totals::lendings);
    }

    /** Average duration, per genre and month of the start, of the lendings started in the period and returned. */
    public List<GenreMonth> averageDurationPerMonth(String start, String end) {
        LocalDate from;
        LocalDate to;
        try {
            from = LocalDate.parse(start);
            to = LocalDate.parse(end);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Expected format is YYYY-MM-DD", ex);
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        List<GenreMonth> months = perMonth(lendings(from, to).stream().filter(row -> row.returned() > 0).toList(),
                totals -> oneDecimal((double) totals.days() / totals.returned()));
        if (months.isEmpty()) {
            throw new NotFoundException("No objects match the provided criteria");
        }
        return months;
    }

    /** Average lendings per day of a month, by genre. */
    public List<GenreValue> averageLendingsPerDay(int year, int month, Page page) {
        Page effective = page != null ? page : new Page();
        YearMonth period = YearMonth.of(year, month);
        List<BookMonth> rows = lendings(period.atDay(1), period.atEndOfMonth());
        return totalsByGenre(rows, booksOf(isbnsOf(rows))).entrySet().stream()
                .skip((long) (effective.getNumber() - 1) * effective.getLimit())
                .limit(effective.getLimit())
                .map(entry -> new GenreValue(entry.getKey(),
                        oneDecimal((double) entry.getValue().lendings() / period.lengthOfMonth())))
                .toList();
    }

    private List<GenreMonth> perMonth(List<BookMonth> rows, Function<Totals, Number> value) {
        Map<String, BookDocument> books = booksOf(isbnsOf(rows));
        Map<String, List<BookMonth>> byMonth = rows.stream()
                .collect(Collectors.groupingBy(BookMonth::month, TreeMap::new, Collectors.toList()));
        List<GenreMonth> result = new ArrayList<>();
        byMonth.forEach((month, monthRows) -> {
            List<GenreValue> values = totalsByGenre(monthRows, books).entrySet().stream()
                    .map(entry -> new GenreValue(entry.getKey(), value.apply(entry.getValue()))).toList();
            if (!values.isEmpty()) {
                YearMonth period = YearMonth.parse(month);
                result.add(new GenreMonth(period.getYear(), period.getMonthValue(), values));
            }
        });
        return result;
    }

    /** By genre name. A book that has not reached the read model yet is left out until its event arrives. */
    private static Map<String, Totals> totalsByGenre(List<BookMonth> rows, Map<String, BookDocument> books) {
        Map<String, Totals> totals = new TreeMap<>();
        for (BookMonth row : rows) {
            BookDocument book = books.get(row.isbn());
            if (book != null && book.getGenre() != null) {
                totals.merge(book.getGenre(), new Totals(row.lendings(), row.returned(), row.days()), Totals::plus);
            }
        }
        return totals;
    }

    /** Lendings started between two days (inclusive; null for no limit), grouped by book and month. */
    private List<BookMonth> lendings(LocalDate from, LocalDate to) {
        // a lending whose start has not arrived yet (events out of order) has no month to count in
        Document startDay = new Document("$ne", null);
        if (from != null) {
            startDay.append("$gte", from.toEpochDay());
        }
        if (to != null) {
            startDay.append("$lte", to.toEpochDay());
        }
        Document returned = new Document("$cond", List.of(
                new Document("$gt", Arrays.asList("$returnedDay", null)), 1L, 0L));
        List<Document> pipeline = List.of(
                new Document("$match", new Document("startDay", startDay)),
                new Document("$group", new Document("_id", new Document("isbn", "$isbn").append("month", "$startMonth"))
                        .append("lendings", new Document("$sum", 1L))
                        .append("returned", new Document("$sum", returned))
                        .append("days", new Document("$sum", duration()))));
        return aggregate(LendingFactDocument.class, pipeline, row -> {
            Document id = row.get("_id", Document.class);
            return new BookMonth(id.getString("isbn"), id.getString("month"), number(row, "lendings"),
                    number(row, "returned"), number(row, "days"));
        });
    }

    /** Null while the lending is active, which $sum and $avg ignore. */
    private static Document duration() {
        return new Document("$subtract", List.of("$returnedDay", "$startDay"));
    }

    private static Map<String, Long> countByBook(List<BookMonth> rows) {
        return rows.stream().collect(Collectors.groupingBy(BookMonth::isbn,
                Collectors.summingLong(BookMonth::lendings)));
    }

    private static Collection<String> isbnsOf(List<BookMonth> rows) {
        return rows.stream().map(BookMonth::isbn).distinct().toList();
    }

    private Map<String, BookDocument> booksOf(Collection<String> isbns) {
        if (isbns.isEmpty()) {
            return Map.of();
        }
        return mongo.find(Query.query(where("_id").in(isbns)), BookDocument.class).stream()
                .collect(Collectors.toMap(BookDocument::getIsbn, Function.identity()));
    }

    /** Through the template, so a MongoDB failure becomes the same exception (and 503) as in every other read. */
    private <T> List<T> aggregate(Class<?> type, List<Document> pipeline, Function<Document, T> mapper) {
        List<T> rows = new ArrayList<>();
        mongo.execute(type, collection -> collection.aggregate(pipeline).map(mapper::apply).into(rows));
        return rows;
    }

    private static long number(Document row, String field) {
        return row.get(field, Number.class).longValue();
    }

    /** One decimal place, as in P1. */
    private static double oneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
