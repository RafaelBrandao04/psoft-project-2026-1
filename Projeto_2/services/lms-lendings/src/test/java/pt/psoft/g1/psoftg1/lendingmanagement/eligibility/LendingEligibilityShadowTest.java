package pt.psoft.g1.psoftg1.lendingmanagement.eligibility;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.features.model.Exposure;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;
import pt.psoft.g1.psoftg1.features.services.FeatureSwitchService;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings;

import java.time.LocalDate;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LendingEligibilityShadowTest {

    private static final String ISBN = "9782826012092";

    private final FeatureSwitchService features = mock(FeatureSwitchService.class);
    private final LendingEligibilityService eligibility = mock(LendingEligibilityService.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final Lending lending = TestLendings.active(TestLendings.TODAY, 15);
    private final LendingEligibilityShadow shadow =
            new LendingEligibilityShadow(features, eligibility, meters, Runnable::run);

    @BeforeEach
    void dark() {
        state(true, Exposure.DARK);
    }

    @Test
    void theSameAnswerIsAMatch() {
        predict(LendingEligibility.accepted("2026/1", "STANDARD", lending.getLimitDate(), 0));
        shadow.afterCreated(lending);
        assertCounts(1, 0, 0, 0);
    }

    @Test
    void anotherDatePolicyOrDecisionIsAMismatch() {
        LocalDate limit = lending.getLimitDate();
        predict(LendingEligibility.accepted("2026/1", "STANDARD", limit.plusDays(1), 0));
        shadow.afterCreated(lending);
        predict(LendingEligibility.accepted("2026/1", "ADAPTIVE", limit, 0));
        shadow.afterCreated(lending);
        predict(LendingEligibility.refused("2026/1", "blocked"));
        shadow.afterCreated(lending);
        assertCounts(0, 3, 0, 0);
    }

    @Test
    void aRefusalIsComparedToo() {
        when(eligibility.check("2026/1", ISBN)).thenReturn(LendingEligibility.refused("2026/1", "blocked"))
                .thenReturn(LendingEligibility.accepted("2026/1", "STANDARD", TestLendings.TODAY, 0));
        shadow.afterRefused("2026/1", ISBN);
        shadow.afterRefused("2026/1", ISBN);
        assertCounts(1, 1, 0, 0);
    }

    @Test
    void aFailureOfTheNewCodeStaysInTheShadow() {
        when(eligibility.checkBefore(any())).thenThrow(new IllegalStateException("bug"));
        assertThatCode(() -> shadow.afterCreated(lending)).doesNotThrowAnyException();
        assertCounts(0, 0, 1, 0);
    }

    @Test
    void aStateThatCannotBeReadRunsNothing() {
        when(features.get(any())).thenThrow(new IllegalStateException("no database"));
        shadow.afterCreated(lending);
        verifyNoInteractions(eligibility);
        assertCounts(0, 0, 1, 0);
    }

    @Test
    void nothingRunsWhenSwitchedOffOrPublic() {
        state(false, Exposure.DARK);
        shadow.afterCreated(lending);
        state(true, Exposure.PUBLIC);
        shadow.afterRefused("2026/1", ISBN);
        verifyNoInteractions(eligibility);
        assertCounts(0, 0, 0, 0);
    }

    @Test
    void aFullQueueDropsTheComparisonAndNotTheLending() {
        LendingEligibilityShadow full = new LendingEligibilityShadow(features, eligibility, meters, task -> {
            throw new RejectedExecutionException();
        });
        assertThatCode(() -> full.afterCreated(lending)).doesNotThrowAnyException();
        assertCounts(0, 0, 0, 1);
    }

    private void state(boolean enabled, Exposure exposure) {
        when(features.get(LendingEligibilityShadow.FEATURE))
                .thenReturn(new FeatureSwitch(LendingEligibilityShadow.FEATURE, enabled, exposure));
    }

    private void predict(LendingEligibility answer) {
        when(eligibility.checkBefore(lending)).thenReturn(answer);
    }

    private void assertCounts(int match, int mismatch, int error, int dropped) {
        assertThat(new double[] {count("match"), count("mismatch"), count("error"), count("dropped")})
                .containsExactly(match, mismatch, error, dropped);
    }

    private double count(String outcome) {
        return meters.get(LendingEligibilityShadow.COMPARISONS).tag("outcome", outcome).counter().count();
    }
}
