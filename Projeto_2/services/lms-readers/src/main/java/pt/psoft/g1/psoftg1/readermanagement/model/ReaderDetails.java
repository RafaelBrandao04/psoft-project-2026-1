package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OptimisticLock;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.readermanagement.services.UpdateReaderRequest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Decoupled ReaderDetails aggregate for lms-readers (Database-per-Service / ISSUE-04 & ISSUE-08).
 * - Uses backend-generated UUID as primary key (Saga Rule #9).
 * - Replicates email (username) and fullName locally so notifications and queries never join lms-authnusers.
 * - Stores genre interests as business names (reader_interests) instead of JPA @ManyToMany Genre.
 * - Tracks membershipStatus (RF2) and blockedForLending with every loss Saga that keeps the block (RF3).
 */
@Entity
@Table(name = "reader_details")
public class ReaderDetails {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Getter
    private UUID id;

    @Embedded
    private ReaderNumber readerNumber;

    @Column(name = "username", nullable = false, unique = true)
    @Getter
    private String username;

    @Column(name = "full_name", nullable = false)
    @Getter
    private String fullName;

    @Embedded
    @Getter
    private BirthDate birthDate;

    @Embedded
    private PhoneNumber phoneNumber;

    @Setter
    @Getter
    @Column(name = "gdpr_consent", nullable = false)
    private boolean gdprConsent;

    @Setter
    @Getter
    @Column(name = "marketing_consent", nullable = false)
    private boolean marketingConsent;

    @Setter
    @Getter
    @Column(name = "third_party_sharing_consent", nullable = false)
    private boolean thirdPartySharingConsent;

    @Getter
    @Column(name = "photo_uri")
    private String photoURI;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reader_interests", joinColumns = @JoinColumn(name = "reader_id"))
    @Column(name = "genre_name", nullable = false)
    private List<String> interestList = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_status", nullable = false, length = 32)
    @Getter
    private ReaderMembershipStatus membershipStatus = ReaderMembershipStatus.ACTIVE;

    @Column(name = "blocked_for_lending", nullable = false)
    @Getter
    private boolean blockedForLending = false;

    @Column(name = "blocked_reason", length = 255)
    @Getter
    private String blockedReason;

    /** Reason of the block by Saga: the reader stays blocked while at least one loss Saga holds it. */
    @ElementCollection
    @CollectionTable(name = "reader_lending_blocks", joinColumns = @JoinColumn(name = "reader_id"))
    @MapKeyColumn(name = "saga_id")
    @Column(name = "reason", nullable = false)
    private Map<UUID, String> lendingBlocks = new HashMap<>();

    /** When lms-authnusers last changed the identity applied here. Not part of the ETag version. */
    @Column(name = "identity_updated_at")
    @OptimisticLock(excluded = true)
    private Instant identityUpdatedAt;

    @Version
    @Getter
    private Long version;

    protected ReaderDetails() {
        // for ORM only
    }

    public ReaderDetails(
            int sequenceNumber,
            String username,
            String fullName,
            String birthDate,
            String phoneNumber,
            boolean gdpr,
            boolean marketing,
            boolean thirdParty,
            String photoURI,
            List<String> interestList,
            int minimumAge) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username (email) must not be null or blank");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name must not be null or blank");
        }
        if (phoneNumber == null) {
            throw new IllegalArgumentException("Phone number must not be null");
        }
        if (!gdpr) {
            throw new IllegalArgumentException("Readers must agree with the GDPR rules");
        }

        this.id = UUID.randomUUID();
        this.readerNumber = new ReaderNumber(sequenceNumber);
        this.username = username.trim();
        this.fullName = fullName.trim();
        this.birthDate = new BirthDate(birthDate, minimumAge);
        this.phoneNumber = new PhoneNumber(phoneNumber);
        this.gdprConsent = true;
        this.marketingConsent = marketing;
        this.thirdPartySharingConsent = thirdParty;
        this.photoURI = photoURI;
        setInterestList(interestList);
        this.membershipStatus = ReaderMembershipStatus.ACTIVE;
        this.blockedForLending = false;
    }

    public ReaderDetails(
            int sequenceNumber,
            String username,
            String fullName,
            String birthDate,
            String phoneNumber,
            boolean gdpr,
            boolean marketing,
            boolean thirdParty,
            String photoURI,
            List<String> interestList) {
        this(sequenceNumber, username, fullName, birthDate, phoneNumber, gdpr, marketing, thirdParty,
                photoURI, interestList, BirthDate.DEFAULT_MINIMUM_AGE);
    }

    public void applyPatch(final long currentVersion, final UpdateReaderRequest request,
                           final String photoURI, final List<String> interestList, final int minimumAge) {
        if (this.version != null && currentVersion != this.version) {
            throw new ConflictException("Provided version does not match latest version of this object");
        }
        if (this.membershipStatus == ReaderMembershipStatus.CLOSED) {
            throw new ConflictException("Cannot update a closed reader membership");
        }
        if (this.membershipStatus == ReaderMembershipStatus.PENDING_CLOSURE) {
            throw new ConflictException("Cannot update a reader with a pending closure");
        }

        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            this.username = request.getUsername().trim();
        }
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            this.fullName = request.getFullName().trim();
        }
        if (request.getBirthDate() != null && !request.getBirthDate().isBlank()) {
            this.birthDate = new BirthDate(request.getBirthDate(), minimumAge);
        }
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            this.phoneNumber = new PhoneNumber(request.getPhoneNumber());
        }
        if (request.getMarketing() != null) {
            this.marketingConsent = request.getMarketing();
        }
        if (request.getThirdParty() != null) {
            this.thirdPartySharingConsent = request.getThirdParty();
        }
        if (photoURI != null) {
            this.photoURI = photoURI;
        }
        if (interestList != null) {
            setInterestList(interestList);
        }
    }

    public void removePhoto(long desiredVersion) {
        if (this.version != null && desiredVersion != this.version) {
            throw new ConflictException("Provided version does not match latest version of this object");
        }
        this.photoURI = null;
    }

    /**
     * Applies the identity of a UserUpdated event emitted by lms-authnusers. Events older than the last one applied
     * are ignored, because redeliveries and replicas can change their order. Returns true if something changed.
     */
    public boolean syncIdentity(String newUsername, String newFullName, Instant occurredAt) {
        if (occurredAt != null) {
            if (this.identityUpdatedAt != null && occurredAt.isBefore(this.identityUpdatedAt)) {
                return false;
            }
            this.identityUpdatedAt = occurredAt;
        }
        boolean changed = false;
        if (newUsername != null && !newUsername.isBlank() && !newUsername.trim().equals(this.username)) {
            this.username = newUsername.trim();
            changed = true;
        }
        if (newFullName != null && !newFullName.isBlank() && !newFullName.trim().equals(this.fullName)) {
            this.fullName = newFullName.trim();
            changed = true;
        }
        return changed;
    }

    /**
     * RF1 support: consolidates sourceGenre into targetGenre in this reader's interests.
     * Returns true if sourceGenre was present and replaced.
     */
    public boolean consolidateInterestGenre(String sourceGenre, String targetGenre) {
        Objects.requireNonNull(sourceGenre, "sourceGenre must not be null");
        Objects.requireNonNull(targetGenre, "targetGenre must not be null");
        if (sourceGenre.equalsIgnoreCase(targetGenre)) {
            return false;
        }

        boolean foundSource = false;
        boolean alreadyHadTarget = false;
        List<String> updated = new ArrayList<>();

        for (String genre : this.interestList) {
            if (genre.equalsIgnoreCase(targetGenre)) {
                alreadyHadTarget = true;
            }
        }

        for (String genre : this.interestList) {
            if (genre.equalsIgnoreCase(sourceGenre)) {
                foundSource = true;
                if (!alreadyHadTarget) {
                    updated.add(targetGenre.trim());
                    alreadyHadTarget = true;
                }
            } else {
                updated.add(genre);
            }
        }

        if (foundSource) {
            this.interestList = updated;
        }
        return foundSource;
    }

    /**
     * RF1 compensation support: reverts a prior genre consolidation for this reader.
     */
    public void revertInterestGenre(String sourceGenre, String targetGenre, boolean targetWasAlreadyPresent) {
        List<String> restored = new ArrayList<>(this.interestList);
        if (!targetWasAlreadyPresent) {
            restored.removeIf(g -> g.equalsIgnoreCase(targetGenre));
        }
        boolean hasSource = restored.stream().anyMatch(g -> g.equalsIgnoreCase(sourceGenre));
        if (!hasSource) {
            restored.add(sourceGenre.trim());
        }
        this.interestList = restored;
    }

    public boolean hasInterest(String genreName) {
        if (genreName == null) {
            return false;
        }
        return this.interestList.stream().anyMatch(g -> g.equalsIgnoreCase(genreName.trim()));
    }

    /**
     * RF2 support: transitions ACTIVE -> PENDING_CLOSURE (Saga Rule #3).
     */
    public void requestClosure() {
        if (this.membershipStatus == ReaderMembershipStatus.CLOSED) {
            throw new ConflictException("Reader membership is already closed");
        }
        if (this.membershipStatus == ReaderMembershipStatus.PENDING_CLOSURE) {
            throw new ConflictException("Reader closure is already pending");
        }
        this.membershipStatus = ReaderMembershipStatus.PENDING_CLOSURE;
    }

    /**
     * RF2 support: transitions PENDING_CLOSURE -> CLOSED once all Saga participants confirm.
     */
    public void completeClosure() {
        if (this.membershipStatus != ReaderMembershipStatus.PENDING_CLOSURE) {
            throw new ConflictException("Cannot complete closure when membership status is " + this.membershipStatus);
        }
        this.membershipStatus = ReaderMembershipStatus.CLOSED;
    }

    /**
     * RF2 compensation/rejection support: reverts PENDING_CLOSURE -> ACTIVE.
     */
    public void cancelClosure() {
        if (this.membershipStatus == ReaderMembershipStatus.PENDING_CLOSURE
                || this.membershipStatus == ReaderMembershipStatus.CLOSED) {
            this.membershipStatus = ReaderMembershipStatus.ACTIVE;
        }
    }

    /**
     * RF3 support: blocks the reader for new lendings on behalf of a Saga. A reader with two lost copies has two
     * blocks, one per Saga. Returns false if this Saga already holds its block.
     */
    public boolean blockForLending(UUID sagaId, String reason) {
        Objects.requireNonNull(sagaId, "sagaId must not be null");
        String effectiveReason = reason != null ? reason : "Book copy reported lost";
        if (this.lendingBlocks.putIfAbsent(sagaId, effectiveReason) != null) {
            return false;
        }
        if (!this.blockedForLending) {
            this.blockedForLending = true;
            this.blockedReason = effectiveReason;
        }
        return true;
    }

    /**
     * RF3 compensation support: removes only the block of the given Saga (Saga Rule #5). The reader can borrow again
     * when no other Saga holds a block. Returns false if this Saga had no block.
     */
    public boolean unblockIfBlockedBySaga(UUID sagaId) {
        if (sagaId == null || this.lendingBlocks.remove(sagaId) == null) {
            return false;
        }
        this.blockedForLending = !this.lendingBlocks.isEmpty();
        this.blockedReason = this.lendingBlocks.values().stream().findFirst().orElse(null);
        return true;
    }

    public Set<UUID> getBlockingSagaIds() {
        return Set.copyOf(this.lendingBlocks.keySet());
    }

    public String getReaderNumber() {
        return this.readerNumber != null ? this.readerNumber.toString() : null;
    }

    public String getPhoneNumber() {
        return this.phoneNumber != null ? this.phoneNumber.toString() : null;
    }

    public List<String> getInterestList() {
        return Collections.unmodifiableList(this.interestList);
    }

    public void setInterestList(List<String> interests) {
        if (interests == null) {
            this.interestList = new ArrayList<>();
            return;
        }
        Set<String> deduplicated = new LinkedHashSet<>();
        for (String interest : interests) {
            if (interest != null && !interest.isBlank()) {
                deduplicated.add(interest.trim());
            }
        }
        this.interestList = new ArrayList<>(deduplicated);
    }
}
