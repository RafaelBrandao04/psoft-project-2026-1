package pt.psoft.g1.psoftg1.experiments.services;

import pt.psoft.g1.psoftg1.experiments.model.ExperimentRun;
import pt.psoft.g1.psoftg1.experiments.model.Variant;

/**
 * What to serve in one request.
 *
 * @param group  the group of the reader, or null when the reader does not count for the experiment
 * @param served the variant to serve: always filled in
 * @param reason "included", or why the reader is out
 */
public record Assignment(ExperimentRun run, Variant group, Variant served, String reason) {

    static final String INCLUDED = "included";

    static Assignment out(ExperimentRun run, Variant served, String reason) {
        return new Assignment(run, null, served, reason);
    }

    static Assignment in(ExperimentRun run, Variant group) {
        return new Assignment(run, group, run.servedTo(group), INCLUDED);
    }

    public boolean included() {
        return group != null;
    }
}
