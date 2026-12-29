package pt.psoft.g1.psoftg1.catalogquery.api;

import java.util.List;
import java.util.function.Function;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.authormanagement.api.AuthorLendingView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookAverageLendingDurationView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookCountView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookView;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.services.CatalogQueryService;
import pt.psoft.g1.psoftg1.catalogquery.services.LendingStatisticsService;
import pt.psoft.g1.psoftg1.catalogquery.services.LendingStatisticsService.BookCount;
import pt.psoft.g1.psoftg1.catalogquery.services.LendingStatisticsService.GenreMonth;
import pt.psoft.g1.psoftg1.catalogquery.services.LendingStatisticsService.GenreValue;
import pt.psoft.g1.psoftg1.catalogquery.services.SuggestionsService;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.genremanagement.api.GenreBookCountView;
import pt.psoft.g1.psoftg1.genremanagement.api.GenreLendingsAvgPerMonthView;
import pt.psoft.g1.psoftg1.genremanagement.api.GenreLendingsCountPerMonthView;
import pt.psoft.g1.psoftg1.genremanagement.api.GenreLendingsView;
import pt.psoft.g1.psoftg1.genremanagement.api.GenreView;
import pt.psoft.g1.psoftg1.genremanagement.services.GetAverageLendingsQuery;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;
import pt.psoft.g1.psoftg1.shared.release.Features;
import pt.psoft.g1.psoftg1.shared.services.SearchRequest;

/** The statistics and suggestions of P1, with its paths, parameters, status codes and bodies (Strangler Fig, TM-03). */
@Tag(name = "Statistics and suggestions (query)")
@RestController
@RequiredArgsConstructor
public class StatisticsController {

    private static final String NO_GENRES = "No genres to show";

    private final LendingStatisticsService statistics;
    private final SuggestionsService suggestions;
    private final CatalogQueryService catalog;
    private final CatalogViewMapper mapper;

    @Operation(summary = "The 5 books most lent in the last year")
    @GetMapping("/api/books/top5")
    public ListResponse<BookCountView> topBooks() {
        return new ListResponse<>(statistics.topBooks().stream().map(this::view).toList());
    }

    @Operation(summary = "Books of the genres the reader is interested in")
    @GetMapping("/api/books/suggestions")
    public ResponseEntity<ListResponse<BookView>> suggestions(final Authentication authentication) {
        List<BookDocument> books = suggestions.suggestionsFor(Features.userOf(authentication));
        // the answer is personal: no shared cache may keep it
        return ResponseEntity.ok().cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.VARY, HttpHeaders.AUTHORIZATION)
                .body(new ListResponse<>(mapper.toBookView(books)));
    }

    @Operation(summary = "Average duration, in days, of the lendings of a book")
    @GetMapping("/api/books/{isbn}/avgDuration")
    public BookAverageLendingDurationView averageDuration(@PathVariable final String isbn) {
        BookAverageLendingDurationView view = new BookAverageLendingDurationView();
        view.setBook(mapper.toBookView(catalog.findBook(isbn)));
        view.setAverageLendingDuration(statistics.averageDuration(isbn));
        return view;
    }

    @Operation(summary = "The 5 authors most lent")
    @GetMapping("/api/authors/top5")
    public ListResponse<AuthorLendingView> topAuthors() {
        return notEmpty(statistics.topAuthors(), "No authors to show",
                author -> new AuthorLendingView(author.name(), author.lendings()));
    }

    @Operation(summary = "The 5 genres with most books")
    @GetMapping("/api/genres/top5")
    public ListResponse<GenreBookCountView> topGenres() {
        return notEmpty(statistics.topGenresByBooks(), NO_GENRES, genre -> {
            GenreView genreView = new GenreView();
            genreView.setGenre(genre.genre());
            GenreBookCountView view = new GenreBookCountView();
            view.setGenreView(genreView);
            view.setBookCount(genre.value().longValue());
            return view;
        });
    }

    @Operation(summary = "Average lendings per day of each genre in a month")
    @PostMapping("/api/genres/avgLendingsPerGenre")
    public ListResponse<GenreLendingsView> averageLendings(
            @Valid @RequestBody final SearchRequest<GetAverageLendingsQuery> request) {
        GetAverageLendingsQuery query = request.getQuery();
        if (query == null) {
            throw new IllegalArgumentException("The year and the month are required");
        }
        return new ListResponse<>(views(statistics.averageLendingsPerDay(query.getYear(), query.getMonth(),
                request.getPage())));
    }

    @Operation(summary = "Lendings of each genre per month in the last 12 months")
    @GetMapping("/api/genres/lendingsPerMonthLastTwelveMonths")
    public ListResponse<GenreLendingsCountPerMonthView> lendingsPerMonth() {
        return notEmpty(statistics.lendingsPerMonthLastYear(), NO_GENRES, (GenreMonth month) ->
                new GenreLendingsCountPerMonthView(month.year(), month.month(), views(month.values())));
    }

    /** P1 has two paths and two names for each date; the clients of both keep working. */
    @Operation(summary = "Average lending duration of each genre per month in a period")
    @GetMapping({ "/api/genres/lendingsAverageDurationPerMonth", "/api/genres/avgLendings" })
    public ListResponse<GenreLendingsAvgPerMonthView> averageDurationPerMonth(
            @RequestParam(value = "startDate", required = false) final String startDate,
            @RequestParam(value = "endDate", required = false) final String endDate,
            @RequestParam(value = "start", required = false) final String startLegacy,
            @RequestParam(value = "end", required = false) final String endLegacy,
            @RequestParam(value = "period", required = false) final String period) {
        if (period != null && !"day".equalsIgnoreCase(period) && !"month".equalsIgnoreCase(period)) {
            throw new IllegalArgumentException("Invalid period: " + period);
        }
        String start = startDate != null ? startDate : startLegacy;
        String end = endDate != null ? endDate : endLegacy;
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end dates are required");
        }
        return notEmpty(statistics.averageDurationPerMonth(start, end), NO_GENRES, (GenreMonth month) ->
                new GenreLendingsAvgPerMonthView(month.year(), month.month(), views(month.values())));
    }

    private BookCountView view(BookCount count) {
        BookCountView view = new BookCountView();
        view.setBookView(mapper.toBookView(count.book()));
        view.setLendingCount(count.lendings());
        return view;
    }

    private static List<GenreLendingsView> views(List<GenreValue> values) {
        return values.stream().map(value -> {
            GenreLendingsView view = new GenreLendingsView();
            view.setGenre(value.genre());
            view.setValue(value.value());
            return view;
        }).toList();
    }

    private static <T, V> ListResponse<V> notEmpty(List<T> items, String message, Function<T, V> view) {
        if (items.isEmpty()) {
            throw new NotFoundException(message);
        }
        return new ListResponse<>(items.stream().map(view).toList());
    }
}
