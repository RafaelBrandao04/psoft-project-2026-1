package pt.psoft.g1.psoftg1.usermanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlagEvaluation;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagService;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.services.UpdateOwnAccountRequest;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

@Tag(name = "OwnAccount")
@RestController
@RequestMapping(path = "api/users/me")
@RequiredArgsConstructor
public class OwnAccountApi {

    private final UserService userService;
    private final UserViewMapper userViewMapper;
    private final FeatureFlagService featureFlagService;

    @Operation(summary = "Gets the authenticated account profile (v1 or v2 depending on gradual-release feature flag)")
    @GetMapping
    public ResponseEntity<OwnAccountView> getOwnAccount(@AuthenticationPrincipal final Jwt jwt) {
        final Long userId = Long.valueOf(jwt.getSubject().split(",", 2)[0]);
        final User user = userService.getActiveOwnAccount(userId);
        final FeatureFlagEvaluation eval = featureFlagService.evaluate(
                FeatureFlagService.ENHANCED_ACCOUNT_PROFILE,
                String.valueOf(userId));
        final OwnAccountView body = eval.active() ? OwnAccountView.v2(user) : OwnAccountView.v1(user);
        return ResponseEntity.ok()
                .header("X-Feature-Flag", eval.flagKey())
                .header("X-Feature-Enabled", Boolean.toString(eval.active()))
                .header("X-Feature-Rollout-Percentage", Integer.toString(eval.rolloutPercentage()))
                .header("X-Feature-Bucket", Integer.toString(eval.bucket()))
                .header("X-Served-By", featureFlagService.getServedBy())
                .body(body);
    }

    @Operation(summary = "Changes username, password or name of the authenticated account")
    @PatchMapping
    public UserView updateOwnAccount(@AuthenticationPrincipal final Jwt jwt,
            @RequestBody @Valid final UpdateOwnAccountRequest request) {
        // The subject is "{id},{username}": the id still identifies the account after the username changes.
        final Long userId = Long.valueOf(jwt.getSubject().split(",", 2)[0]);
        return userViewMapper.toUserView(userService.updateOwnAccount(userId, request));
    }
}
