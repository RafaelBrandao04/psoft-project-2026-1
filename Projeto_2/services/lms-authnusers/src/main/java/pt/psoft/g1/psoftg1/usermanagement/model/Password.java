package pt.psoft.g1.psoftg1.usermanagement.model;

/**
 * Password policy. It only validates: the plain-text password is never kept (User stores the BCrypt hash).
 */
public final class Password {
    private static final String REGEX_VALID = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9\\W]).{8,}$";

    private Password() {
    }

    public static void validate(String newPasswd) {
        if (newPasswd == null || newPasswd.isEmpty() || !newPasswd.matches(REGEX_VALID)) {
            throw new IllegalArgumentException(
                    "Given Password is not valid. It must contain at least 8 characters, 1 upper case letter, 1 lower case letter and 1 number or special character.");
        }
    }
}
