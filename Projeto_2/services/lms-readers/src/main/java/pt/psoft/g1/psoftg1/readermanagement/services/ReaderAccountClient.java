package pt.psoft.g1.psoftg1.readermanagement.services;

/**
 * Port to the login accounts owned by lms-authnusers. Credentials only cross this port: they are never stored in
 * readers_1 nor placed in a domain event.
 */
public interface ReaderAccountClient {

    /**
     * Creates the READER account. Safe to repeat: if the account already exists and the same password opens it, the
     * call succeeds, so a registration interrupted half-way can simply be sent again.
     */
    void registerReader(String username, String password, String fullName);

    /** Changes the account of the owner of the access token. Null fields stay as they are. */
    void updateOwnAccount(String accessToken, String username, String password, String fullName);
}
