package pt.psoft.g1.psoftg1.features.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * State of a feature, shared by all the replicas in the database of the service. The kill switch ({@code enabled}) is
 * separate from the exposure, so that turning the feature on again does not expose it to more people than before.
 */
@Entity
@Table(name = "feature_switches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeatureSwitch {

    public static final int MAX_REASON = 255;

    @Id
    @Column(length = 64)
    private String feature;

    @Column(nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Exposure exposure;

    /** 0 is the state of the configuration, before any change; each change adds 1. */
    @Column(nullable = false)
    private int revision;

    @Column(name = "changed_by", length = 256)
    private String changedBy;

    @Column(name = "changed_at")
    private Instant changedAt;

    @Column(length = MAX_REASON)
    private String reason;

    /** Null until saved: two replicas making the first change at the same time cannot both succeed. */
    @Version
    private Long version;

    public FeatureSwitch(String feature, boolean enabled, Exposure exposure) {
        if (feature == null || feature.isBlank()) {
            throw new IllegalArgumentException("feature is required");
        }
        if (exposure == null) {
            throw new IllegalArgumentException("exposure is required");
        }
        this.feature = feature;
        this.enabled = enabled;
        this.exposure = exposure;
    }

    /** A null enabled or exposure keeps the current value. */
    public void change(Boolean enabled, Exposure exposure, String changedBy, String reason, Instant now) {
        if (enabled == null && exposure == null) {
            throw new IllegalArgumentException("enabled or exposure is required");
        }
        if (changedBy == null || changedBy.isBlank()) {
            throw new IllegalArgumentException("changedBy is required");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason is required");
        }
        if (reason.length() > MAX_REASON) {
            throw new IllegalArgumentException("reason must have at most " + MAX_REASON + " characters");
        }
        if (enabled != null) {
            this.enabled = enabled;
        }
        if (exposure != null) {
            this.exposure = exposure;
        }
        this.changedBy = changedBy;
        this.reason = reason;
        this.changedAt = now;
        this.revision++;
    }

    /** @param previewAllowed the caller asked for the preview and belongs to the staff */
    public boolean isVisible(boolean previewAllowed) {
        return enabled && (exposure == Exposure.PUBLIC || previewAllowed);
    }

    public boolean runsInShadow() {
        return enabled && exposure == Exposure.DARK;
    }
}
