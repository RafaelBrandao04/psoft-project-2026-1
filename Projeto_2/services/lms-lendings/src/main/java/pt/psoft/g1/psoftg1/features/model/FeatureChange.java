package pt.psoft.g1.psoftg1.features.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** One line of the history of a feature: the state after each change, who made it and why. Never updated. */
@Entity
@Table(name = "feature_changes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeatureChange {

    /** "feature#revision": the same revision cannot be written twice. */
    @Id
    @Column(length = 80)
    private String id;

    @Column(nullable = false, length = 64)
    private String feature;

    @Column(nullable = false)
    private int revision;

    @Column(nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Exposure exposure;

    @Column(name = "changed_by", nullable = false, length = 256)
    private String changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(nullable = false, length = FeatureSwitch.MAX_REASON)
    private String reason;

    public FeatureChange(FeatureSwitch state) {
        this.id = state.getFeature() + "#" + state.getRevision();
        this.feature = state.getFeature();
        this.revision = state.getRevision();
        this.enabled = state.isEnabled();
        this.exposure = state.getExposure();
        this.changedBy = state.getChangedBy();
        this.changedAt = state.getChangedAt();
        this.reason = state.getReason();
    }
}
