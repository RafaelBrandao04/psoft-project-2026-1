package pt.psoft.g1.psoftg1.usermanagement.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import pt.psoft.g1.psoftg1.usermanagement.model.Role;
import pt.psoft.g1.psoftg1.usermanagement.model.User;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Backward-compatible superset of {@link UserView} returned by {@code GET /api/users/me}.
 * When {@code enhanced-account-profile} is inactive for the subject, {@code profileVersion} is {@code "v1"}
 * and {@code accountSummary} is omitted. When active, {@code profileVersion} is {@code "v2"} and
 * {@code accountSummary} is populated.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OwnAccountView(
        String id,
        String username,
        String fullName,
        String profileVersion,
        AccountSummaryView accountSummary) {

    public record AccountSummaryView(
            boolean enabled,
            List<String> roles,
            String createdAt,
            String modifiedAt) {
    }

    public static OwnAccountView v1(final User user) {
        return new OwnAccountView(
                formatId(user.getId()),
                user.getUsername(),
                formatName(user),
                "v1",
                null);
    }

    public static OwnAccountView v2(final User user) {
        final List<String> roles = user.getAuthorities().stream()
                .map(Role::getAuthority)
                .sorted()
                .toList();
        final AccountSummaryView summary = new AccountSummaryView(
                user.isEnabled(),
                roles,
                formatDateTime(user.getCreatedAt()),
                formatDateTime(user.getModifiedAt()));
        return new OwnAccountView(
                formatId(user.getId()),
                user.getUsername(),
                formatName(user),
                "v2",
                summary);
    }

    private static String formatId(final Long id) {
        return id != null ? id.toString() : null;
    }

    private static String formatName(final User user) {
        return user.getName() != null ? user.getName().getName() : null;
    }

    private static String formatDateTime(final LocalDateTime value) {
        return value != null ? value.toString() : null;
    }
}
