package pt.psoft.g1.psoftg1.shared.release;

import java.util.Collection;

/**
 * Whether one request sees a feature, and why: the cohort of its user and the stage and version of the release that
 * decided it. {@code version} is null when the feature was never released (stage OFF by default).
 */
public record ExposureDecision(String feature, Cohort cohort, ReleaseStage stage, Long version, boolean exposed) {

    public static ExposureDecision of(String feature, String user, ReleaseStage stage, Collection<String> internalUsers,
            Collection<String> betaUsers, Long version) {
        ReleaseStage effective = stage != null ? stage : ReleaseStage.OFF;
        Cohort cohort = Cohort.of(user, internalUsers, betaUsers);
        return new ExposureDecision(feature, cohort, effective, version, effective.exposes(cohort));
    }

    /** Label used in metrics and logs. */
    public String decisionLabel() {
        return exposed ? "exposed" : "hidden";
    }
}
