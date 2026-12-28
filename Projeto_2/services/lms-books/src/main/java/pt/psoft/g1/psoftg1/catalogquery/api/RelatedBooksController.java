package pt.psoft.g1.psoftg1.catalogquery.api;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import pt.psoft.g1.psoftg1.bookmanagement.api.BookView;
import pt.psoft.g1.psoftg1.catalogquery.release.FeatureExposureService;
import pt.psoft.g1.psoftg1.catalogquery.services.RelatedBooksService;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;
import pt.psoft.g1.psoftg1.shared.release.ExposureDecision;
import pt.psoft.g1.psoftg1.shared.release.Features;

/**
 * Related books, under the beta release (ISSUE-22 / #51). A user outside the audience of the current stage gets 404,
 * as if the path did not exist. Every exposed request is timed per cohort and outcome
 * ({@code lms_feature_requests_seconds}, with the buckets of the latency guardrail), the usage and reliability metrics
 * of the beta. The answer depends on who
 * asks, so it is never stored by a shared cache.
 */
@Tag(name = "Books (query)")
@RestController
@RequiredArgsConstructor
public class RelatedBooksController {

    private final FeatureExposureService exposureService;
    private final RelatedBooksService relatedBooksService;
    private final CatalogViewMapper mapper;
    private final MeterRegistry meterRegistry;

    /**
     * Fixed buckets, with the 300 ms of the latency guardrail of the beta among them: the share of requests within
     * the guardrail is read exactly, and every replica exposes the same few series.
     */
    static final Duration[] LATENCY_BUCKETS = Stream.of(1, 2, 5, 10, 25, 50, 100, 200, 300, 500, 1000, 2000, 5000)
            .map(Duration::ofMillis).toArray(Duration[]::new);

    public record RelatedBookView(BookView book, int score, List<String> reasons) {
    }

    @Operation(summary = "Books related to a book by author and genre (released by stages: internal, beta, general)")
    @GetMapping("/api/books/{isbn}/related")
    public ResponseEntity<ListResponse<RelatedBookView>> related(@PathVariable final String isbn,
            @RequestParam(value = "limit", required = false) final Integer limit,
            final Authentication authentication) {
        ExposureDecision decision = exposureService.decide(Features.RELATED_BOOKS, authentication);
        if (!decision.exposed()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "error";
        try {
            List<RelatedBookView> related = relatedBooksService.related(isbn, limit).stream()
                    .map(r -> new RelatedBookView(mapper.toBookView(r.book()), r.score(), r.reasons())).toList();
            outcome = "ok";
            return ResponseEntity.ok().cacheControl(CacheControl.noStore().cachePrivate())
                    .header(HttpHeaders.VARY, HttpHeaders.AUTHORIZATION).body(new ListResponse<>(related));
        } catch (NotFoundException | IllegalArgumentException clientError) {
            outcome = "client_error";
            throw clientError;
        } finally {
            sample.stop(Timer.builder("lms.feature.requests").tag("feature", Features.RELATED_BOOKS)
                    .tag("cohort", decision.cohort().label()).tag("outcome", outcome)
                    .serviceLevelObjectives(LATENCY_BUCKETS).register(meterRegistry));
        }
    }
}
