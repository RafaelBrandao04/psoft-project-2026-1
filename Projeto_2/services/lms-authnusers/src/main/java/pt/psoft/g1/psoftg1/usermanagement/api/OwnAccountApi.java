package pt.psoft.g1.psoftg1.usermanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.usermanagement.services.UpdateOwnAccountRequest;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

@Tag(name = "OwnAccount")
@RestController
@RequestMapping(path = "api/users/me")
@RequiredArgsConstructor
public class OwnAccountApi {

    private final UserService userService;
    private final UserViewMapper userViewMapper;

    @Operation(summary = "Changes username, password or name of the authenticated account")
    @PatchMapping
    public UserView updateOwnAccount(@AuthenticationPrincipal final Jwt jwt,
            @RequestBody @Valid final UpdateOwnAccountRequest request) {
        // The subject is "{id},{username}": the id still identifies the account after the username changes.
        final Long userId = Long.valueOf(jwt.getSubject().split(",", 2)[0]);
        return userViewMapper.toUserView(userService.updateOwnAccount(userId, request));
    }
}
