package pt.psoft.g1.psoftg1.genremanagement.api;

import java.net.URI;
import java.util.UUID;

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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;
import pt.psoft.g1.psoftg1.genremanagement.services.ConsolidateGenreRequest;
import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;

/**
 * Process API of RF1 (TM-03): a single request starts the Saga. The answer is 202 Accepted because the result
 * depends on lms-readers; the client follows the Location header to the status resource.
 */
@Tag(name = "Genres", description = "RF1 — genre consolidation")
@RestController
@RequestMapping("/api/genres/consolidations")
@RequiredArgsConstructor
public class GenreConsolidationController {

    private static final String RETRY_AFTER_SECONDS = "2";

    private final GenreConsolidationService consolidationService;

    @Operation(summary = "Consolidates a redundant genre into another existing genre (asynchronous Saga)")
    @PostMapping
    public ResponseEntity<GenreConsolidationView> consolidate(@Valid @RequestBody ConsolidateGenreRequest request) {
        GenreConsolidation saga = consolidationService.start(request.sourceGenre(), request.targetGenre());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{sagaId}").buildAndExpand(saga.getSagaId()).toUri();
        return ResponseEntity.accepted()
                .location(location)
                .header("Retry-After", RETRY_AFTER_SECONDS)
                .body(GenreConsolidationView.of(saga));
    }

    @Operation(summary = "State of a genre consolidation Saga")
    @GetMapping("/{sagaId}")
    public ResponseEntity<GenreConsolidationView> status(@PathVariable UUID sagaId) {
        return ResponseEntity.ok(GenreConsolidationView.of(consolidationService.findBySagaId(sagaId)));
    }
}
