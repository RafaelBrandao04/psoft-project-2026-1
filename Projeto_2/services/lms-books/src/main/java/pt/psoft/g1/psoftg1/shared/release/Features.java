package pt.psoft.g1.psoftg1.shared.release;

import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The features whose exposure is controlled by a release, and how the user of a request is identified. */
public final class Features {

    /** {@code GET /api/books/{isbn}/related}: books related to a book by author and genre. */
    public static final String RELATED_BOOKS = "related-books";

    public static final Set<String> KNOWN = Set.of(RELATED_BOOKS);

    private Features() {
    }

    /**
     * The username of the request: lms-authnusers puts {@code "<id>,<username>"} in the subject of the JWT. Other
     * authentications (tests) give the name. Null when there is no authenticated user.
     */
    public static String userOf(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String name = authentication instanceof JwtAuthenticationToken jwt ? jwt.getToken().getSubject()
                : authentication.getName();
        if (name == null) {
            return null;
        }
        int comma = name.indexOf(',');
        return Cohort.normalise(comma >= 0 ? name.substring(comma + 1) : name);
    }
}
