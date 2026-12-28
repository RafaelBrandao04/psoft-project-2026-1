package pt.psoft.g1.psoftg1.featureflags.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for runtime updates to a gradual-release feature flag (no redeploy).
 */
public record UpdateFeatureFlagRequest(
        @NotNull Boolean enabled,
        @NotNull @Min(0) @Max(100) Integer rolloutPercentage,
        @Size(max = 255) String reason) {
}
