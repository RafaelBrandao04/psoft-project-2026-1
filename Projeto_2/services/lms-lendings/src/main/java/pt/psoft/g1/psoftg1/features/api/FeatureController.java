package pt.psoft.g1.psoftg1.features.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;
import pt.psoft.g1.psoftg1.features.services.FeatureSwitchService;
import pt.psoft.g1.psoftg1.shared.api.AuthenticatedUser;
import pt.psoft.g1.psoftg1.shared.services.ConcurrencyService;

import java.util.List;

/** Dark launch and kill switch of the features of this service, for the staff (see SecurityConfig). */
@Tag(name = "Features", description = "Runtime state of the features, changed without a deployment")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/lendings/features/{feature}")
public class FeatureController {

    private final FeatureSwitchService service;
    private final ConcurrencyService concurrencyService;

    @Operation(summary = "Gets the state of a feature")
    @GetMapping
    public ResponseEntity<FeatureView> get(@PathVariable("feature") final String feature) {
        return respond(service.get(feature));
    }

    @Operation(summary = "Gets every change of a feature, from the oldest")
    @GetMapping("/history")
    public List<FeatureView> history(@PathVariable("feature") final String feature) {
        return service.history(feature).stream().map(FeatureView::of).toList();
    }

    @Operation(summary = "Changes the state of a feature. If-Match is optional: an emergency does not wait for a read")
    @PatchMapping
    public ResponseEntity<FeatureView> change(final Authentication authentication,
            @PathVariable("feature") final String feature,
            @RequestHeader(value = ConcurrencyService.IF_MATCH, required = false) final String ifMatch,
            @Valid @RequestBody final ChangeFeatureRequest request) {
        Long expected = ifMatch == null || ifMatch.isBlank() ? null
                : concurrencyService.getVersionFromIfMatchHeader(ifMatch);
        return respond(service.change(feature, request.enabled(), request.exposure(), expected,
                AuthenticatedUser.username(authentication), request.reason()));
    }

    private static ResponseEntity<FeatureView> respond(FeatureSwitch state) {
        return ResponseEntity.ok().eTag(Integer.toString(state.getRevision())).body(FeatureView.of(state));
    }
}
