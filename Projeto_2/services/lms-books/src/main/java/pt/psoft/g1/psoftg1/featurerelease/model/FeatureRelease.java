package pt.psoft.g1.psoftg1.featurerelease.model;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.psoft.g1.psoftg1.shared.release.Cohort;
import pt.psoft.g1.psoftg1.shared.release.ExposureDecision;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

/**
 * The release of one feature (ISSUE-22 / #51): its stage and the explicit audiences of the internal and beta stages.
 * Owned by the command side, published to the query side as FeatureReleaseChanged through the Outbox. Every change
 * records who made it, when and why, and increments the version.
 */
@Entity
@Table(name = "feature_release")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeatureRelease {

    public static final int MAX_AUDIENCE = 500;
    public static final int MAX_REASON = 300;

    @Id
    @Column(length = 64)
    private String feature;

    @Version
    private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReleaseStage stage;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feature_release_internal_user", joinColumns = @JoinColumn(name = "feature"))
    @Column(name = "username", nullable = false, length = 320)
    @Getter(AccessLevel.NONE)
    private Set<String> internalUsers = new TreeSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feature_release_beta_user", joinColumns = @JoinColumn(name = "feature"))
    @Column(name = "username", nullable = false, length = 320)
    @Getter(AccessLevel.NONE)
    private Set<String> betaUsers = new TreeSet<>();

    @Column(name = "changed_by", length = 320)
    private String changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(length = MAX_REASON)
    private String reason;

    /** A feature that was never released: nobody sees it. */
    public static FeatureRelease off(String feature, Instant now) {
        if (feature == null || feature.isBlank()) {
            throw new IllegalArgumentException("A release needs the name of its feature");
        }
        FeatureRelease release = new FeatureRelease();
        release.feature = feature;
        release.stage = ReleaseStage.OFF;
        release.changedAt = now;
        return release;
    }

    /**
     * Moves the feature to a stage with the given audiences. The usernames are normalised (trimmed, lower case) and
     * kept sorted, so the same request always gives the same state.
     */
    public void change(ReleaseStage newStage, Collection<String> internal, Collection<String> beta, String by,
            String why, Instant now) {
        Objects.requireNonNull(newStage, "The stage is mandatory");
        Set<String> newInternal = audience(internal, "internal");
        Set<String> newBeta = audience(beta, "beta");
        if (why != null && why.length() > MAX_REASON) {
            throw new IllegalArgumentException("The reason has more than " + MAX_REASON + " characters");
        }
        this.stage = newStage;
        this.internalUsers.clear();
        this.internalUsers.addAll(newInternal);
        this.betaUsers.clear();
        this.betaUsers.addAll(newBeta);
        this.changedBy = by;
        this.reason = why;
        this.changedAt = now;
    }

    public Set<String> getInternalUsers() {
        return Collections.unmodifiableSet(internalUsers);
    }

    public Set<String> getBetaUsers() {
        return Collections.unmodifiableSet(betaUsers);
    }

    public ExposureDecision decide(String user) {
        return ExposureDecision.of(feature, user, stage, internalUsers, betaUsers, version);
    }

    private static Set<String> audience(Collection<String> users, String which) {
        Set<String> result = new TreeSet<>();
        if (users == null) {
            return result;
        }
        for (String user : users) {
            String key = Cohort.normalise(user);
            if (key == null || !key.matches("^[^@\\s,]+@[^@\\s,]+$")) {
                throw new IllegalArgumentException("Invalid username in the " + which + " audience: " + user);
            }
            result.add(key);
        }
        if (result.size() > MAX_AUDIENCE) {
            throw new IllegalArgumentException("The " + which + " audience has more than " + MAX_AUDIENCE + " users");
        }
        return result;
    }
}
