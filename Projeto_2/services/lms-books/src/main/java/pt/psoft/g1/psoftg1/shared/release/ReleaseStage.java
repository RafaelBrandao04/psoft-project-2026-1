package pt.psoft.g1.psoftg1.shared.release;

/**
 * Who a feature is exposed to (ISSUE-22 / #51, internal / beta access). Each stage includes the audiences of the
 * previous one: OFF nobody, INTERNAL the internal users, BETA the internal and the beta users, GENERAL everyone. The
 * stage is release configuration, changed at run time: moving between stages needs no new deployment.
 */
public enum ReleaseStage {
    OFF, INTERNAL, BETA, GENERAL;

    /** Whether a user of this cohort sees the feature in this stage. */
    public boolean exposes(Cohort cohort) {
        return switch (this) {
            case OFF -> false;
            case INTERNAL -> cohort == Cohort.INTERNAL;
            case BETA -> cohort == Cohort.INTERNAL || cohort == Cohort.BETA;
            case GENERAL -> true;
        };
    }
}
