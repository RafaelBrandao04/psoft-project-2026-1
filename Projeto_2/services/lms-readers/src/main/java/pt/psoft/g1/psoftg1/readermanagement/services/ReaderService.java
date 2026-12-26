package pt.psoft.g1.psoftg1.readermanagement.services;

import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.shared.services.Page;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReaderService {

    /** Registers a reader: login account in lms-authnusers first, reader profile here second. */
    ReaderDetails create(CreateReaderRequest request, String photoURI);

    /** Creates only the reader profile, for an account that already exists in lms-authnusers (seed data). */
    ReaderDetails createForExistingAccount(CreateReaderRequest request, String photoURI);

    /** Updates the profile. Username, password and name also change in the account of the owner of accessToken. */
    ReaderDetails updateByUsername(String username, UpdateReaderRequest request, long desiredVersion, String photoURI,
            String accessToken);

    Optional<ReaderDetails> findByReaderNumber(String readerNumber);

    List<ReaderDetails> findByPhoneNumber(String phoneNumber);

    Optional<ReaderDetails> findByUsername(String username);

    List<ReaderDetails> findByFullNameContaining(String name);

    List<ReaderDetails> findAll();

    Optional<ReaderDetails> removeReaderPhoto(String readerNumber, long desiredVersion);

    List<ReaderDetails> searchReaders(Page page, SearchReadersQuery query);

    void syncUserIdentity(String username, String previousUsername, String fullName, Instant occurredAt);

    int consolidateGenreInterests(UUID sagaId, String sourceGenre, String targetGenre);

    int revertGenreConsolidation(UUID sagaId);

    boolean blockReaderForLoss(UUID sagaId, String readerNumber, String reason);

    boolean unblockReaderForLossCompensation(UUID sagaId, String readerNumber);
}
