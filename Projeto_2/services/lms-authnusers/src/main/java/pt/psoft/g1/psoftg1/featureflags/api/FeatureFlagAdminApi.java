package pt.psoft.g1.psoftg1.featureflags.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlag;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlagEvaluation;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagService;
import pt.psoft.g1.psoftg1.usermanagement.model.Role;

import java.util.List;

/**
 * Administrative API for inspecting and adjusting gradual-release feature flags at runtime
 * without redeploying any replica.
 */
@Tag(name = "FeatureFlagsAdmin", description = "Runtime control of gradual-release feature flags")
@RestController
@RequestMapping(path = "api/admin/feature-flags")
@RolesAllowed({ Role.ADMIN, Role.LIBRARIAN })
@RequiredArgsConstructor
public class FeatureFlagAdminApi {

    private final FeatureFlagService featureFlagService;

    @Operation(summary = "Lists all feature flags stored in the shared database")
    @GetMapping
    public List<FeatureFlagView> list() {
        final String servedBy = featureFlagService.getServedBy();
        return featureFlagService.listFlags().stream()
                .map(flag -> FeatureFlagView.from(flag, servedBy))
                .toList();
    }

    @Operation(summary = "Gets a single feature flag by key")
    @GetMapping("{flagKey}")
    public FeatureFlagView get(@PathVariable final String flagKey) {
        final FeatureFlag flag = featureFlagService.getFlag(flagKey);
        return FeatureFlagView.from(flag, featureFlagService.getServedBy());
    }

    @Operation(summary = "Updates a feature flag enable state and rollout percentage (0..100) at runtime")
    @PutMapping("{flagKey}")
    public FeatureFlagView update(
            @PathVariable final String flagKey,
            @AuthenticationPrincipal final Jwt jwt,
            @RequestBody @Valid final UpdateFeatureFlagRequest request) {
        final String actor = resolveActor(jwt);
        final FeatureFlag updated = featureFlagService.updateFlag(
                flagKey,
                request.enabled(),
                request.rolloutPercentage(),
                actor,
                request.reason());
        return FeatureFlagView.from(updated, featureFlagService.getServedBy());
    }

    @Operation(summary = "Diagnostic read-only evaluation of a feature flag for a specific subject key")
    @GetMapping("{flagKey}/evaluate")
    public FeatureFlagEvaluation evaluate(
            @PathVariable final String flagKey,
            @RequestParam("subject") final String subject) {
        return featureFlagService.previewEvaluation(flagKey, subject);
    }

    private static String resolveActor(final Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            return "admin";
        }
        final String subject = jwt.getSubject();
        final int commaIdx = subject.indexOf(',');
        if (commaIdx >= 0 && commaIdx + 1 < subject.length()) {
            return subject.substring(commaIdx + 1).trim();
        }
        return subject.trim();
    }
}
