package pt.psoft.g1.psoftg1.experiments.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ExperimentRunTest {

    private static final Instant NOW = Instant.parse("2026-12-30T10:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    @Test
    void theFirstRunStartsFromTheControl() {
        ExperimentRun run = start(null, 50, false);
        assertThat(run.getId()).isEqualTo("exp#1");
        assertThat(run.getExperiment()).isEqualTo("exp");
        assertThat(run.getRun()).isEqualTo(1);
        assertThat(run.getParticipation()).isEqualTo(50);
        assertThat(run.isAaTest()).isFalse();
        assertThat(run.isRunning()).isTrue();
        assertThat(run.everyoneElse()).isEqualTo(Variant.A);
        assertThat(run.getStartedBy()).isEqualTo("maria");
        assertThat(run.getStartReason()).isEqualTo("why");
        assertThat(run.getStartedAt()).isEqualTo(NOW);
        assertThat(run.getDecision()).isNull();
        assertThat(run.getVersion()).isNull();
    }

    @Test
    void theDecisionEndsTheRunAndIsTheBaselineOfTheNext() {
        ExperimentRun run = start(null, 50, false);
        run.decide(Variant.B, "ana", "better", LATER);
        assertThat(run.isRunning()).isFalse();
        assertThat(run.getEndedAt()).isEqualTo(LATER);
        assertThat(run.everyoneElse()).isEqualTo(Variant.B);
        assertThat(run.getDecidedBy()).isEqualTo("ana");
        assertThat(run.getDecisionReason()).isEqualTo("better");
        assertThat(run.getDecision()).isEqualTo(Variant.B);

        ExperimentRun next = start(run, 100, false);
        assertThat(next.getRun()).isEqualTo(2);
        assertThat(next.getId()).isEqualTo("exp#2");
        assertThat(next.everyoneElse()).isEqualTo(Variant.B);
        assertThat(next.getBaseline()).isEqualTo(Variant.B);
    }

    @Test
    void decidingAgainKeepsTheEndOfTheRun() {
        ExperimentRun run = start(null, 50, false);
        run.decide(Variant.A, "ana", "stopped", LATER);
        run.decide(Variant.B, "maria", "analysed", LATER.plusSeconds(5));
        assertThat(run.getEndedAt()).isEqualTo(LATER);
        assertThat(run.getDecidedAt()).isEqualTo(LATER.plusSeconds(5));
        assertThat(run.everyoneElse()).isEqualTo(Variant.B);
    }

    @Test
    void inAnAaTestBothGroupsGetA() {
        assertThat(start(null, 50, true).servedTo(Variant.B)).isEqualTo(Variant.A);
        assertThat(start(null, 50, true).isAaTest()).isTrue();
        assertThat(start(null, 50, false).servedTo(Variant.B)).isEqualTo(Variant.B);
        assertThat(start(null, 50, false).servedTo(Variant.A)).isEqualTo(Variant.A);
    }

    @Test
    void theParticipationGoesFrom1To100() {
        assertThat(start(null, 1, false).getParticipation()).isEqualTo(1);
        assertThat(start(null, 100, false).getParticipation()).isEqualTo(100);
        assertThatIllegalArgumentException().isThrownBy(() -> start(null, 0, false));
        assertThatIllegalArgumentException().isThrownBy(() -> start(null, 101, false));
    }

    @Test
    void refusesIncompleteChanges() {
        ExperimentRun running = start(null, 50, false);
        assertThatIllegalStateException().isThrownBy(() -> start(running, 50, false));
        for (String blank : new String[] {null, " "}) {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> ExperimentRun.start(blank, null, 50, false, "maria", "why", NOW));
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> ExperimentRun.start("exp", null, 50, false, blank, "why", NOW));
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> ExperimentRun.start("exp", null, 50, false, "maria", blank, NOW));
            assertThatIllegalArgumentException().isThrownBy(() -> running.decide(Variant.A, blank, "why", NOW));
            assertThatIllegalArgumentException().isThrownBy(() -> running.decide(Variant.A, "ana", blank, NOW));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> running.decide(null, "ana", "why", NOW));
        assertThatIllegalArgumentException().isThrownBy(
                () -> running.decide(Variant.B, "ana", "x".repeat(ExperimentRun.MAX_REASON + 1), NOW));
        assertThat(running.isRunning()).isTrue();
        running.decide(Variant.B, "ana", "x".repeat(ExperimentRun.MAX_REASON), NOW);
        assertThat(running.isRunning()).isFalse();
    }

    @Test
    void anExposureIsIdentifiedByRunAndReader() {
        assertThat(Exposure.id(start(null, 50, false), "2026/4")).isEqualTo("exp#1:2026/4");
        assertThat(Exposure.shown(List.of("1", "2"))).isEqualTo(",1,2,");
    }

    private static ExperimentRun start(ExperimentRun previous, int participation, boolean aaTest) {
        return ExperimentRun.start("exp", previous, participation, aaTest, "maria", "why", NOW);
    }
}
