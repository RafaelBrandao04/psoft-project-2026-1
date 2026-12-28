package pt.psoft.g1.psoftg1.featureflags.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;

import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Shared-state feature flag persisted in PostgreSQL (T_FEATURE_FLAG) so all replicas
 * of {@code lms-authnusers} converge on the same exposure configuration without redeploy.
 */
@Entity
@Table(name = "T_FEATURE_FLAG")
@Getter
public class FeatureFlag {

    private static final Pattern FLAG_KEY_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-_]{1,99}$");
    private static final int MIN_PERCENTAGE = 0;
    private static final int MAX_PERCENTAGE = 100;

    @Id
    @Column(name = "FLAG_KEY", length = 100, nullable = false)
    private String flagKey;

    @Version
    private Long version;

    /**
     * Master switch: when {@code false}, exposure is immediately disabled for all subjects (kill switch).
     */
    @Column(nullable = false)
    private boolean enabled;

    /**
     * Percentage of subjects (0..100) included when {@link #enabled} is {@code true}.
     */
    @Column(name = "ROLLOUT_PERCENTAGE", nullable = false)
    private int rolloutPercentage;

    @Column(length = 255)
    private String description;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @Column(name = "UPDATED_BY", nullable = false, length = 120)
    private String updatedBy;

    @Column(name = "LAST_CHANGE_REASON", length = 255)
    private String lastChangeReason;

    protected FeatureFlag() {
        // for JPA only
    }

    public static FeatureFlag create(
            final String flagKey,
            final boolean enabled,
            final int rolloutPercentage,
            final String description,
            final String updatedBy,
            final String reason) {
        validateFlagKey(flagKey);
        validatePercentage(rolloutPercentage);
        validateActor(updatedBy);

        final FeatureFlag flag = new FeatureFlag();
        flag.flagKey = flagKey;
        flag.enabled = enabled;
        flag.rolloutPercentage = rolloutPercentage;
        flag.description = description;
        flag.updatedAt = Instant.now();
        flag.updatedBy = updatedBy.trim();
        flag.lastChangeReason = reason;
        return flag;
    }

    public void updateRollout(
            final boolean enabled,
            final int rolloutPercentage,
            final String updatedBy,
            final String reason) {
        validatePercentage(rolloutPercentage);
        validateActor(updatedBy);

        this.enabled = enabled;
        this.rolloutPercentage = rolloutPercentage;
        this.updatedAt = Instant.now();
        this.updatedBy = updatedBy.trim();
        this.lastChangeReason = reason;
    }

    public FeatureFlagEvaluation evaluateFor(final String subjectKey) {
        final int bucket = RolloutBucket.compute(this.flagKey, subjectKey);
        final boolean active = this.enabled && bucket < this.rolloutPercentage;
        return new FeatureFlagEvaluation(this.flagKey, active, bucket, this.rolloutPercentage, this.enabled);
    }

    private static void validateFlagKey(final String flagKey) {
        if (flagKey == null || !FLAG_KEY_PATTERN.matcher(flagKey).matches()) {
            throw new IllegalArgumentException(
                    "flagKey must match " + FLAG_KEY_PATTERN.pattern() + " (got: " + flagKey + ")");
        }
    }

    private static void validatePercentage(final int percentage) {
        if (percentage < MIN_PERCENTAGE || percentage > MAX_PERCENTAGE) {
            throw new IllegalArgumentException(
                    "rolloutPercentage must be between 0 and 100 (got: " + percentage + ")");
        }
    }

    private static void validateActor(final String updatedBy) {
        if (updatedBy == null || updatedBy.isBlank()) {
            throw new IllegalArgumentException("updatedBy must not be null or blank");
        }
    }
}
