package pt.psoft.g1.psoftg1.lendingmanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.lendingmanagement.model.BookCopyLoss;
import pt.psoft.g1.psoftg1.lendingmanagement.services.BookCopyLossService;

import java.util.UUID;

/**
 * Process API of RF3 (TM-03): a single request starts the Saga. The answer is 202 Accepted because the result depends
 * on lms-books and lms-readers; the client follows the Location header to the status resource.
 */
@Tag(name = "Lendings", description = "RF3: lost copy of an active lending")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/lendings")
public class BookCopyLossController {

    private static final String RETRY_AFTER_SECONDS = "2";

    private final BookCopyLossService lossService;

    @Operation(summary = "Reports the copy of an active lending as lost (asynchronous Saga)")
    @PostMapping("/{year}/{seq}/loss")
    public ResponseEntity<BookCopyLossView> report(@PathVariable("year") final Integer year,
            @PathVariable("seq") final Integer seq) {
        BookCopyLoss loss = lossService.report(year + "/" + seq);
        return ResponseEntity.accepted()
                .location(ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/api/lendings/losses/{sagaId}").buildAndExpand(loss.getSagaId()).toUri())
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .body(BookCopyLossView.of(loss));
    }

    @Operation(summary = "State of a lost copy Saga")
    @GetMapping("/losses/{sagaId}")
    public ResponseEntity<BookCopyLossView> status(@PathVariable("sagaId") final UUID sagaId) {
        return ResponseEntity.ok(BookCopyLossView.of(lossService.findBySagaId(sagaId)));
    }
}
