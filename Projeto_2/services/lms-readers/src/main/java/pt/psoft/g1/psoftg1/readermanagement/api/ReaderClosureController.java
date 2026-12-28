package pt.psoft.g1.psoftg1.readermanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService;

import java.net.URI;
import java.util.UUID;

/**
 * Process API of RF2 (TM-03): a single request starts the reader membership closure and account deactivation Saga.
 * Answers 202 Accepted because completion depends on lms-lendings and lms-authnusers; the client polls Location.
 */
@Tag(name = "Readers", description = "RF2 — reader membership closure")
@RestController
@RequestMapping("/api/readers")
@RequiredArgsConstructor
public class ReaderClosureController {

    private static final String RETRY_AFTER_SECONDS = "2";

    private final ReaderClosureSagaService closureSagaService;

    @Operation(summary = "Closes a reader's membership and disables their account (asynchronous Saga)")
    @PostMapping("/{year}/{seq}/closure-requests")
    public ResponseEntity<ReaderClosureView> requestClosure(
            @PathVariable("year") @Parameter(description = "The year of the Reader number") final Integer year,
            @PathVariable("seq") @Parameter(description = "The sequential of the Reader number") final Integer seq) {
        ReaderClosureSaga saga = closureSagaService.start(year + "/" + seq);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/readers/closure-requests/{sagaId}")
                .buildAndExpand(saga.getSagaId())
                .toUri();
        return ResponseEntity.accepted()
                .location(location)
                .header("Retry-After", RETRY_AFTER_SECONDS)
                .body(ReaderClosureView.of(saga));
    }

    @Operation(summary = "Gets the status of a reader membership closure Saga")
    @GetMapping("/closure-requests/{sagaId}")
    public ResponseEntity<ReaderClosureView> status(@PathVariable("sagaId") final UUID sagaId) {
        return ResponseEntity.ok(ReaderClosureView.of(closureSagaService.findBySagaId(sagaId)));
    }
}
