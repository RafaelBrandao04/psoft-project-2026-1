package pt.psoft.g1.psoftg1.features.api;

import pt.psoft.g1.psoftg1.features.model.Exposure;
import pt.psoft.g1.psoftg1.features.model.FeatureChange;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;

import java.time.Instant;

public record FeatureView(String feature, int revision, boolean enabled, Exposure exposure, String changedBy,
                          Instant changedAt, String reason) {

    static FeatureView of(FeatureSwitch s) {
        return new FeatureView(s.getFeature(), s.getRevision(), s.isEnabled(), s.getExposure(), s.getChangedBy(),
                s.getChangedAt(), s.getReason());
    }

    static FeatureView of(FeatureChange c) {
        return new FeatureView(c.getFeature(), c.getRevision(), c.isEnabled(), c.getExposure(), c.getChangedBy(),
                c.getChangedAt(), c.getReason());
    }
}
