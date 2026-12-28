package pt.psoft.g1.psoftg1.lendingmanagement.model;

/** How a lending ended. An active lending has no outcome. LOST is set when the RF3 Saga completes. */
public enum LendingOutcome {
    RETURNED,
    LOST
}
