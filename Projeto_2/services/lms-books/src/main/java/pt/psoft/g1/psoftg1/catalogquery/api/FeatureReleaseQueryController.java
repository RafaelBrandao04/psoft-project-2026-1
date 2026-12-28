package pt.psoft.g1.psoftg1.catalogquery.api;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import pt.psoft.g1.psoftg1.catalogquery.model.FeatureReleaseDocument;
import pt.psoft.g1.psoftg1.catalogquery.release.FeatureExposureService;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.release.Features;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

/**
 * The release of a feature as this query replica applies it (through its cache): what the release scripts poll to
 * know that a change reached the replicas before checking who sees the feature (ISSUE-22 / #51).
 */
@Tag(name = "Feature releases")
@RestController
@RequiredArgsConstructor
public class FeatureReleaseQueryController {

    private final FeatureExposureService exposureService;

    public record AppliedReleaseView(String feature, String stage, List<String> internalUsers,
            List<String> betaUsers, Long version, String changedBy, String changedAt, String reason) {
    }

    @Operation(summary = "The release of a feature applied by the query side (stage OFF when never released)")
    @GetMapping("/api/admin/features/{feature}")
    public ResponseEntity<AppliedReleaseView> applied(@PathVariable final String feature) {
        if (!Features.KNOWN.contains(feature)) {
            throw new NotFoundException("Unknown feature: " + feature);
        }
        AppliedReleaseView view = exposureService.release(feature).map(FeatureReleaseQueryController::view)
                .orElseGet(() -> new AppliedReleaseView(feature, ReleaseStage.OFF.name(), List.of(), List.of(),
                        null, null, null, null));
        ResponseEntity.BodyBuilder ok = ResponseEntity.ok();
        if (view.version() != null) {
            ok.eTag(Long.toString(view.version()));
        }
        return ok.body(view);
    }

    private static AppliedReleaseView view(FeatureReleaseDocument release) {
        return new AppliedReleaseView(release.getFeature(), release.getStage(), release.getInternalUsers(),
                release.getBetaUsers(), release.getVersion(), release.getChangedBy(),
                release.getChangedAt() == null ? null : release.getChangedAt().toString(), release.getReason());
    }
}
