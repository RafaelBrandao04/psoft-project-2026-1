package pt.psoft.g1.psoftg1.shared.release;

import java.util.Collection;
import java.util.Locale;

/**
 * The audience a user belongs to for one feature, from the explicit lists of its release (never from the role: a role
 * says what a user may do, not whether they agreed to try unfinished functionality). Internal wins over beta.
 */
public enum Cohort {
    INTERNAL, BETA, PUBLIC;

    public static Cohort of(String user, Collection<String> internalUsers, Collection<String> betaUsers) {
        String key = normalise(user);
        if (key == null) {
            return PUBLIC;
        }
        if (internalUsers != null && internalUsers.contains(key)) {
            return INTERNAL;
        }
        if (betaUsers != null && betaUsers.contains(key)) {
            return BETA;
        }
        return PUBLIC;
    }

    /** The audience lists hold usernames (e-mails) in lower case, trimmed. */
    public static String normalise(String user) {
        if (user == null || user.isBlank()) {
            return null;
        }
        return user.trim().toLowerCase(Locale.ROOT);
    }

    /** Label used in metrics and logs. */
    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
