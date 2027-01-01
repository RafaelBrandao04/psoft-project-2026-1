package pt.psoft.g1.psoftg1.readermanagement.model;

/**
 * Membership lifecycle status supporting Saga RF2 (TM-09).
 */
public enum ReaderMembershipStatus {
    ACTIVE,
    PENDING_CLOSURE,
    CLOSED
}
