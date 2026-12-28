package pt.psoft.g1.psoftg1.featurerelease.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.featurerelease.services.FeatureReleaseService;
import pt.psoft.g1.psoftg1.shared.release.ExposureDecision;
import pt.psoft.g1.psoftg1.shared.release.Features;

/**
 * The feedback channel of the beta (ISSUE-22 / #51): a user who sees the related books says whether they were useful.
 * Counted per cohort ({@code lms_feature_feedback_total}); a user who does not see the feature gets the same 404 as
 * for a path that does not exist.
 */
@Tag(name = "Feature releases")
@RestController
@RequiredArgsConstructor
public class RelatedBooksFeedbackController {

    private final FeatureReleaseService releaseService;
    private final BookRepository bookRepository;
    private final MeterRegistry meterRegistry;

    public record Feedback(Boolean useful) {
    }

    @Operation(summary = "Feedback on the related books of a book (only for users who see the feature)")
    @PostMapping("/api/books/{isbn}/related/feedback")
    public ResponseEntity<Void> feedback(@PathVariable final String isbn, @RequestBody final Feedback feedback,
            final Authentication authentication) {
        ExposureDecision decision = releaseService.decide(Features.RELATED_BOOKS, Features.userOf(authentication));
        if (!decision.exposed()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (feedback == null || feedback.useful() == null) {
            throw new IllegalArgumentException("'useful' is mandatory (true or false)");
        }
        if (bookRepository.findByIsbn(isbn).isEmpty()) {
            throw new NotFoundException("Book not found: " + isbn);
        }
        meterRegistry.counter("lms.feature.feedback", "feature", Features.RELATED_BOOKS, "cohort",
                decision.cohort().label(), "useful", feedback.useful().toString()).increment();
        return ResponseEntity.noContent().build();
    }
}
