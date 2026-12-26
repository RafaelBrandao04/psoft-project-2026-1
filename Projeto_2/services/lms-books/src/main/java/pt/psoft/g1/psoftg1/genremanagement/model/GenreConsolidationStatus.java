package pt.psoft.g1.psoftg1.genremanagement.model;

/** State of the RF1 Saga, seen from lms-books (the service that starts it and waits for the replies). */
public enum GenreConsolidationStatus {
    /** Requested; the catalogue is still unchanged and lms-books waits for lms-readers. */
    PENDING,
    /** lms-readers confirmed: books reclassified and the redundant genre removed. */
    COMPLETED,
    /** lms-readers refused the step; nothing changed in either service. */
    FAILED,
    /** No reply before the deadline; lms-readers is told to undo whatever it changed. */
    CANCELLED
}
