package pt.psoft.g1.psoftg1.lendingmanagement.model;

/**
 * Business key of a lending, "{year}/{sequential}" (same format as P1). It identifies the lending in every event, so
 * the other services never see a database key (Saga rule #9).
 */
public record LendingNumber(int year, int sequential) {

    public LendingNumber {
        if (year < 1970 || year > 9999) {
            throw new IllegalArgumentException("Invalid year component of lending number: " + year);
        }
        if (sequential <= 0) {
            throw new IllegalArgumentException("Sequential component of lending number must be positive");
        }
    }

    public static LendingNumber parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Lending number cannot be null");
        }
        int slash = value.indexOf('/');
        if (slash != 4 || value.length() < 6) {
            throw new IllegalArgumentException("Lending number has wrong format. It should be \"{year}/{sequential}\"");
        }
        try {
            return new LendingNumber(Integer.parseInt(value.substring(0, slash)),
                    Integer.parseInt(value.substring(slash + 1)));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Lending number has wrong format. It should be \"{year}/{sequential}\"",
                    ex);
        }
    }

    @Override
    public String toString() {
        return year + "/" + sequential;
    }
}
