package pt.psoft.g1.psoftg1.shared.api;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import pt.psoft.g1.psoftg1.shared.model.Role;

/** Who made the request, read from the JWT issued by lms-authnusers (sub = "{userId},{username}"). */
public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

    public static String username(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("User is not logged in");
        }
        String sub = authentication.getPrincipal() instanceof Jwt jwt ? jwt.getSubject() : authentication.getName();
        if (sub == null || sub.isBlank()) {
            throw new AccessDeniedException("User is not logged in");
        }
        return sub.contains(",") ? sub.split(",", 2)[1] : sub;
    }

    public static boolean isLibrarian(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + Role.LIBRARIAN).equals(a.getAuthority()));
    }
}
