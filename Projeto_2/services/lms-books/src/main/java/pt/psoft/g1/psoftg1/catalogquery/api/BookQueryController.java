package pt.psoft.g1.psoftg1.catalogquery.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookView;
import pt.psoft.g1.psoftg1.bookmanagement.services.SearchBooksQuery;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.services.CatalogQueryService;
import pt.psoft.g1.psoftg1.inventorymanagement.api.BookCopyView;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;
import pt.psoft.g1.psoftg1.shared.services.SearchRequest;

/**
 * Reads of books and copies, answered from the read model (query side of TM-01). Same paths, parameters and bodies as
 * the endpoints of the supplied service: the gateway sends GET/HEAD here and the writes to the command side. The ETag
 * is the version of the book in the command side, so a client can read here and send it in the If-Match of a PATCH.
 */
@Tag(name = "Books (query)", description = "Reads of the catalogue from the read model")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/books")
public class BookQueryController {

    private final CatalogQueryService queryService;
    private final CatalogViewMapper mapper;

    @Operation(summary = "Gets Books by title or genre (contains) or author name (starts with)")
    @GetMapping
    public ListResponse<BookView> findBooks(@RequestParam(value = "title", required = false) final String title,
            @RequestParam(value = "genre", required = false) final String genre,
            @RequestParam(value = "authorName", required = false) final String authorName) {
        return new ListResponse<>(mapper.toBookView(queryService.findBooks(title, genre, authorName)));
    }

    @Operation(summary = "Gets a specific Book by isbn")
    @GetMapping("/{isbn}")
    public ResponseEntity<BookView> findByIsbn(@PathVariable final String isbn) {
        BookDocument book = queryService.findBook(isbn);
        return ResponseEntity.ok().eTag(Long.toString(book.getVersion())).body(mapper.toBookView(book));
    }

    @Operation(summary = "Searches Books: every given field is a prefix (AND), paginated")
    @PostMapping("/search")
    public ListResponse<BookView> searchBooks(@Valid @RequestBody final SearchRequest<SearchBooksQuery> request) {
        SearchBooksQuery query = request.getQuery() != null ? request.getQuery() : new SearchBooksQuery();
        return new ListResponse<>(mapper.toBookView(queryService.searchBooks(request.getPage(), query.getTitle(),
                query.getGenre(), query.getAuthorName())));
    }

    @Operation(summary = "Lists the copies of a book and their state")
    @GetMapping("/{isbn}/copies")
    public ListResponse<BookCopyView> findCopies(@PathVariable final String isbn) {
        return new ListResponse<>(queryService.findCopies(isbn).stream().map(mapper::toCopyView).toList());
    }

    @Operation(summary = "Gets one copy of a book")
    @GetMapping("/{isbn}/copies/{copyId}")
    public ResponseEntity<BookCopyView> findCopy(@PathVariable final String isbn, @PathVariable final String copyId) {
        var copy = queryService.findCopy(isbn, copyId);
        return ResponseEntity.ok().eTag(Long.toString(copy.getVersion())).body(mapper.toCopyView(copy));
    }
}
