package pt.psoft.g1.psoftg1.featurerelease.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.featurerelease.services.FeatureReleaseService;
import pt.psoft.g1.psoftg1.shared.release.Features;

/**
 * Release control of the command side (ISSUE-22 / #51). The change is stored and published at once; the query
 * replicas apply it shortly after, so the answer is 202 with the read model resource where it becomes visible.
 */
@Tag(name = "Feature releases", description = "Who sees each feature: stage and audiences, changed without deploying")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/features")
public class FeatureReleaseController {

    private final FeatureReleaseService releaseService;

    @Operation(summary = "Moves a feature to a stage (OFF, INTERNAL, BETA, GENERAL) with its internal and beta users")
    @PutMapping("/{feature}")
    public ResponseEntity<FeatureReleaseView> change(@PathVariable final String feature,
            @RequestBody final FeatureReleaseService.Change change, final Authentication authentication) {
        FeatureRelease release = releaseService.change(feature, change, Features.userOf(authentication));
        return ResponseEntity.accepted().location(URI.create("/api/admin/features/" + feature))
                .eTag(Long.toString(release.getVersion())).body(FeatureReleaseView.of(release));
    }

    public record FeatureReleaseView(String feature, String stage, List<String> internalUsers,
            List<String> betaUsers, Long version, String changedBy, String changedAt, String reason) {

        static FeatureReleaseView of(FeatureRelease release) {
            return new FeatureReleaseView(release.getFeature(), release.getStage().name(),
                    List.copyOf(release.getInternalUsers()), List.copyOf(release.getBetaUsers()),
                    release.getVersion(), release.getChangedBy(),
                    release.getChangedAt() == null ? null : release.getChangedAt().toString(), release.getReason());
        }
    }
}
