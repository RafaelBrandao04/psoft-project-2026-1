package pt.psoft.g1.psoftg1.experiments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * One run of an A/B experiment, from the start to the decision. The last run is the state of the experiment and the
 * others are its history. The participation never changes during a run: the readers who entered before and after would
 * not be comparable. To change it, stop this run and start another.
 */
@Entity
@Table(name = "experiment_runs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExperimentRun {

    public static final int MAX_REASON = 255;

    /** "experiment#run": two replicas cannot start the same run. */
    @Id
    @Column(length = 80)
    private String id;

    @Column(nullable = false, length = 64)
    private String experiment;

    @Column(nullable = false)
    private int run;

    /** Percentage of the eligible readers who take part; they are split in half between A and B. */
    @Column(nullable = false)
    private int participation;

    /** A/A test: both groups get A, so any difference between them is noise or a defect of the experiment. */
    @Column(name = "aa_test", nullable = false)
    private boolean aaTest;

    /** What whoever does not take part gets during the run: the decision of the run before. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    private Variant baseline;

    @Column(name = "started_by", nullable = false, length = 256)
    private String startedBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "start_reason", nullable = false, length = MAX_REASON)
    private String startReason;

    @Column(name = "ended_at")
    private Instant endedAt;

    /** What everyone gets after the run. */
    @Enumerated(EnumType.STRING)
    @Column(length = 1)
    private Variant decision;

    @Column(name = "decided_by", length = 256)
    private String decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason", length = MAX_REASON)
    private String decisionReason;

    /** Null until saved: the second of two simultaneous starts fails instead of replacing the first. */
    @Version
    private Long version;

    public static ExperimentRun start(String experiment, ExperimentRun previous, int participation, boolean aaTest,
            String startedBy, String reason, Instant now) {
        if (experiment == null || experiment.isBlank()) {
            throw new IllegalArgumentException("experiment is required");
        }
        if (previous != null && previous.isRunning()) {
            throw new IllegalStateException("run " + previous.run + " has not ended");
        }
        if (participation < 1 || participation > 100) {
            throw new IllegalArgumentException("participation must be between 1 and 100");
        }
        ExperimentRun started = new ExperimentRun();
        started.experiment = experiment;
        started.run = previous == null ? 1 : previous.run + 1;
        started.id = experiment + "#" + started.run;
        started.participation = participation;
        started.aaTest = aaTest;
        started.baseline = previous == null ? Variant.A : previous.decision;
        started.startedBy = required(startedBy, "startedBy");
        started.startReason = reason(reason);
        started.startedAt = now;
        return started;
    }

    /** Ends the run the first time; after that only changes what everyone gets. */
    public void decide(Variant decision, String decidedBy, String reason, Instant now) {
        if (decision == null) {
            throw new IllegalArgumentException("decision is required");
        }
        this.decidedBy = required(decidedBy, "decidedBy");
        this.decisionReason = reason(reason);
        this.decision = decision;
        this.decidedAt = now;
        if (endedAt == null) {
            this.endedAt = now;
        }
    }

    public boolean isRunning() {
        return endedAt == null;
    }

    /** What whoever does not take part gets now. */
    public Variant everyoneElse() {
        return isRunning() ? baseline : decision;
    }

    public Variant servedTo(Variant group) {
        return aaTest ? Variant.A : group;
    }

    private static String reason(String reason) {
        String value = required(reason, "reason");
        if (value.length() > MAX_REASON) {
            throw new IllegalArgumentException("reason must have at most " + MAX_REASON + " characters");
        }
        return value;
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }
}
