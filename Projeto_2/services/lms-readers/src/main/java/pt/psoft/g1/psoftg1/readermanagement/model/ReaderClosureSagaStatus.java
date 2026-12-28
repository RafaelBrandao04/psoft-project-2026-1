package pt.psoft.g1.psoftg1.readermanagement.model;

/**
 * Lifecycle states of the RF2 reader closure Saga (ISSUE-09).
 */
public enum ReaderClosureSagaStatus {
    PENDING,
    COMPLETED,
    REJECTED,
    FAILED,
    CANCELLED
}
