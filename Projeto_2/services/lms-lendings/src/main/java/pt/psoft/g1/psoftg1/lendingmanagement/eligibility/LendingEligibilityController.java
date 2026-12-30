package pt.psoft.g1.psoftg1.lendingmanagement.eligibility;

import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import pt.psoft.g1.psoftg1.features.services.FeatureSwitchService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingService;
import pt.psoft.g1.psoftg1.shared.api.AuthenticatedUser;

/**
 * GET /api/lendings/eligibility, launched dark (ISSUE-21 / #50). While it is dark, or switched off, whoever may not see
 * it gets the same 404 as in a route that does not exist. Not in the OpenAPI document for the same reason: remove
 * {@code @Hidden}, the switch and the shadow once the feature is public for good.
 */
@Hidden
@RestController
@RequiredArgsConstructor
public class LendingEligibilityController {

    /** The value is the name of the feature. It is not a secret: only the staff may preview, and that comes in the JWT. */
    static final String PREVIEW_HEADER = "X-LMS-Preview";
    private static final String FEATURE = LendingEligibilityShadow.FEATURE;

    private final FeatureSwitchService features;
    private final LendingEligibilityService eligibility;
    private final LendingService lendingService;
    private final MeterRegistry meters;

    /** readerNumber is optional only for Spring: a 400 before the switch is checked would show that the route exists. */
    @GetMapping("/api/lendings/eligibility")
    public ResponseEntity<LendingEligibility> check(final Authentication authentication,
            final HttpServletRequest request,
            @RequestHeader(value = PREVIEW_HEADER, required = false) final String preview,
            @RequestParam(value = "readerNumber", required = false) final String readerNumber,
            @RequestParam(value = "isbn", required = false) final String isbn)
            throws NoResourceFoundException {
        boolean staff = AuthenticatedUser.isLibrarian(authentication);
        boolean visible = features.get(FEATURE).isVisible(staff && FEATURE.equals(preview));
        meters.counter("feature_requests", "feature", FEATURE, "outcome", visible ? "served" : "hidden").increment();
        if (!visible) {
            throw new NoResourceFoundException(HttpMethod.GET, request.getRequestURI().substring(1));
        }
        if (readerNumber == null || readerNumber.isBlank()) {
            throw new IllegalArgumentException("readerNumber is required");
        }
        if (!staff && !lendingService.readerNumberOfUsername(AuthenticatedUser.username(authentication))
                .filter(readerNumber::equals).isPresent()) {
            throw new AccessDeniedException("Readers can only check their own eligibility");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(eligibility.check(readerNumber, isbn == null || isbn.isBlank() ? null : isbn));
    }
}
