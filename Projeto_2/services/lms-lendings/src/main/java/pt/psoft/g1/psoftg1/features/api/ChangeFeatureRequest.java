package pt.psoft.g1.psoftg1.features.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pt.psoft.g1.psoftg1.features.model.Exposure;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;

/** Only what changes: {"enabled": false} is the kill switch and keeps the exposure. The reason is always needed. */
public record ChangeFeatureRequest(Boolean enabled, Exposure exposure,
                                   @NotBlank @Size(max = FeatureSwitch.MAX_REASON) String reason) {
}
