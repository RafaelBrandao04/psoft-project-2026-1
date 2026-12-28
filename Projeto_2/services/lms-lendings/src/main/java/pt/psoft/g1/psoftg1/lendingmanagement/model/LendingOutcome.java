package pt.psoft.g1.psoftg1.lendingmanagement.model;

/** How a lending ended. An active lending has no outcome. LOST is set by the RF3 Saga (#40). */
public enum LendingOutcome {
    RETURNED,
    LOST
}
