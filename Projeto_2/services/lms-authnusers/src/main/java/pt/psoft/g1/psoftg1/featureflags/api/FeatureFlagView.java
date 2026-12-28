package pt.psoft.g1.psoftg1.featureflags.api;

import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlag;

import java.time.Instant;

/**
 * Public administrative view of a shared-state feature flag.
 */
public record FeatureFlagView(
        String flagKey,
        boolean enabled,
        int rolloutPercentage,
        String description,
        Instant updatedAt,
        String updatedBy,
        String lastChangeReason,
        String servedBy) {

    public static FeatureFlagView from(final FeatureFlag flag, final String servedBy) {
        return new FeatureFlagView(
                flag.getFlagKey(),
                flag.isEnabled(),
                flag.getRolloutPercentage(),
                flag.getDescription(),
                flag.getUpdatedAt(),
                flag.getUpdatedBy(),
                flag.getLastChangeReason(),
                servedBy);
    }
}
