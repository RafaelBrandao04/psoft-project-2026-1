package pt.psoft.g1.psoftg1.featureflags.model;

/**
 * Immutable result of evaluating a gradual-release feature flag for a single subject.
 */
public record FeatureFlagEvaluation(
        String flagKey,
        boolean active,
        int bucket,
        int rolloutPercentage,
        boolean flagEnabled) {
}
