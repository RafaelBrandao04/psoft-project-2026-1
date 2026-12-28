package pt.psoft.g1.psoftg1.shared.events;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Full state of the release of a feature after a change (FeatureReleaseChanged, ISSUE-22 / #51). Like the catalogue
 * events it carries the whole state and the version, so every query replica converges on the last change whatever the
 * order of delivery.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FeatureReleaseEventPayload(
        String feature,
        String stage,
        List<String> internalUsers,
        List<String> betaUsers,
        String changedBy,
        Instant changedAt,
        String reason,
        Long version) {
}
