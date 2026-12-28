package pt.psoft.g1.psoftg1.lendingmanagement.model;

/** State of the RF3 Saga, seen from lms-lendings (the service that starts it and waits for the replies). */
public enum BookCopyLossStatus {
    /** Reported; the lending is still active and lms-lendings waits for lms-books and lms-readers. */
    PENDING,
    /** Both confirmed: lending closed as LOST, copy lost and reader blocked. */
    COMPLETED,
    /** A participant refused its step; the other one is told to undo whatever it changed. */
    FAILED,
    /** A reply is missing after the deadline; both participants are told to undo whatever they changed. */
    CANCELLED
}
