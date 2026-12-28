package pt.psoft.g1.psoftg1.replicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Local copy of a reader of lms-readers (ReaderRegistered / ReaderUpdated). It answers "who is this reader and may he
 * borrow?" without calling lms-readers on every lending (CQRS projection, ASR-AVAIL / ASR-PERF).
 *
 * <p>closureSagaId is state of lms-lendings, not of lms-readers: while the RF2 Saga that verified the reader has no
 * loans is open, new lendings are refused, so the "no active loans" answer stays true until the membership is closed.
 */
@Entity
@Table(name = "reader_replicas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReaderReplica {

    public static final String ACTIVE = "ACTIVE";
    public static final String CLOSED = "CLOSED";

    @Id
    @Column(name = "reader_number", length = 32)
    private String readerNumber;

    @Column(length = 256)
    private String username;

    @Column(name = "full_name", length = 256)
    private String fullName;

    /** As published by lms-readers (ACTIVE, PENDING_CLOSURE, CLOSED); unknown until the first reader event. */
    @Column(name = "membership_status", length = 32)
    private String membershipStatus;

    @Column(name = "blocked_for_lending", nullable = false)
    private boolean blockedForLending;

    /** occurredAt of the last reader event applied: older events arriving late are ignored. */
    @Column(name = "last_event_at")
    private Instant lastEventAt;

    @Column(name = "closure_saga_id")
    private UUID closureSagaId;

    @Version
    private long version;

    public ReaderReplica(String readerNumber) {
        if (readerNumber == null || readerNumber.isBlank()) {
            throw new IllegalArgumentException("readerNumber is required");
        }
        this.readerNumber = readerNumber;
    }

    /**
     * Applies the state published by lms-readers; returns false when the event is older than the one applied. A closed
     * membership never reopens: ReaderMembershipClosed comes on another queue, so an older event may arrive after it.
     */
    public boolean apply(String username, String fullName, String membershipStatus, boolean blockedForLending,
            Instant occurredAt) {
        if (occurredAt != null && lastEventAt != null && occurredAt.isBefore(lastEventAt)) {
            return false;
        }
        this.username = username;
        this.fullName = fullName;
        if (!CLOSED.equals(this.membershipStatus)) {
            this.membershipStatus = membershipStatus;
        }
        this.blockedForLending = blockedForLending;
        if (occurredAt != null) {
            this.lastEventAt = occurredAt;
        }
        return true;
    }

    /**
     * RF3: lms-readers blocked the reader because of a lost copy. Returns false when a newer reader event was already
     * applied, because that one carries the current state; an older one arriving later is ignored by {@link #apply}.
     */
    public boolean blockForLoss(Instant blockedAt) {
        if (blockedAt == null) {
            throw new IllegalArgumentException("blockedAt is required");
        }
        if (lastEventAt != null && blockedAt.isBefore(lastEventAt)) {
            return false;
        }
        this.blockedForLending = true;
        this.lastEventAt = blockedAt;
        return true;
    }

    /** Why the reader may not start a new lending, or null when he may. */
    public String lendingRefusal() {
        if (closureSagaId != null) {
            return "Reader " + readerNumber + " is closing the membership";
        }
        if (!ACTIVE.equals(membershipStatus)) {
            return "Reader " + readerNumber + " membership is " + membershipStatus;
        }
        if (blockedForLending) {
            return "Reader " + readerNumber + " is blocked for new lendings";
        }
        return null;
    }

    /**
     * RF2: holds new lendings while the closure Saga is open. Repeating it for the same Saga changes nothing; returns
     * false when another Saga already holds the reader.
     */
    public boolean holdForClosure(UUID sagaId) {
        if (sagaId == null) {
            throw new IllegalArgumentException("sagaId is required");
        }
        if (closureSagaId != null && !closureSagaId.equals(sagaId)) {
            return false;
        }
        this.closureSagaId = sagaId;
        return true;
    }

    /** RF2 compensation: releases the hold only when this Saga placed it (Saga rule: only who changed state undoes). */
    public boolean releaseClosure(UUID sagaId) {
        if (closureSagaId == null || !closureSagaId.equals(sagaId)) {
            return false;
        }
        this.closureSagaId = null;
        return true;
    }

    /** RF2 end: the membership is closed for good; the lending history is kept. */
    public void closeMembership(UUID sagaId) {
        this.membershipStatus = CLOSED;
        if (closureSagaId != null && closureSagaId.equals(sagaId)) {
            this.closureSagaId = null;
        }
    }
}
