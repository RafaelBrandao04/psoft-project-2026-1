package pt.psoft.g1.psoftg1.catalogquery.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.authormanagement.api.AuthorCoAuthorBooksView;
import pt.psoft.g1.psoftg1.authormanagement.api.AuthorView;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookView;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.services.CatalogQueryService;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;

/** Reads of authors from the read model, with the paths and representations of the supplied service. */
@Tag(name = "Authors (query)", description = "Reads of authors from the read model")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/authors")
public class AuthorQueryController {

    private final CatalogQueryService queryService;
    private final CatalogViewMapper mapper;

    @Operation(summary = "Know the details of an author")
    @GetMapping("/{authorNumber}")
    public ResponseEntity<AuthorView> findByAuthorNumber(
            @PathVariable("authorNumber") @Parameter(description = "The number of the Author to find") final Long authorNumber) {
        AuthorDocument author = queryService.findAuthor(authorNumber);
        return ResponseEntity.ok().eTag(Long.toString(author.getVersion())).body(mapper.toAuthorView(author));
    }

    @Operation(summary = "Search authors by name (starts with)")
    @GetMapping
    public ListResponse<AuthorView> findByName(@RequestParam("name") final String name) {
        return new ListResponse<>(mapper.toAuthorView(queryService.findAuthorsByName(name)));
    }

    @Operation(summary = "Know the books of an author")
    @GetMapping("/{authorNumber}/books")
    public ListResponse<BookView> getBooksByAuthorNumber(@PathVariable("authorNumber") final Long authorNumber) {
        return new ListResponse<>(mapper.toBookView(queryService.findBooksOfAuthor(authorNumber)));
    }

    @Operation(summary = "Get co-authors and their respective books for a specific author")
    @GetMapping("/{authorNumber}/coauthors")
    public AuthorCoAuthorBooksView getAuthorWithCoAuthors(@PathVariable("authorNumber") final Long authorNumber) {
        AuthorDocument author = queryService.findAuthor(authorNumber);
        return mapper.toAuthorCoAuthorBooksView(author, queryService.findCoAuthors(authorNumber));
    }
}
