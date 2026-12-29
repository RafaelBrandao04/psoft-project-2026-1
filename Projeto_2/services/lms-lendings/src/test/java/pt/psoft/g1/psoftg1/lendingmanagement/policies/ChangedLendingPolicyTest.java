package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOnTime;

/** The two policies of the specification with the parameters a librarian can change while the system runs. */
class ChangedLendingPolicyTest {

    private final StandardLendingPolicy standard = new StandardLendingPolicy(3, 15, 2, 12, 200);
    private final AdaptiveLendingPolicy adaptive = new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 7, 2, 200);

    @Test
    void theStandardPolicyKeepsWhatWasNotChanged() {
        StandardLendingPolicy changed = standard.with(20, 4, 50);

        assertThat(changed.getMaxLendingPeriodInDays()).isEqualTo(20);
        assertThat(changed.lendingPeriodInDays(List.of())).isEqualTo(20);
        assertThat(changed.getMaxActiveLendings()).isEqualTo(4);
        assertThat(changed.getFineValuePerDayInCents()).isEqualTo(50);
        assertThat(changed.renewalPeriodInDays(activeOnTime(), List.of())).isEqualTo(12);
        assertThat(changed.getPriority()).isEqualTo(10);
        assertThat(standard.getMaxLendingPeriodInDays()).isEqualTo(15);
        assertThat(standard.getMaxActiveLendings()).isEqualTo(3);
    }

    @Test
    void theAdaptivePolicyChangesItsLongPeriod() {
        AdaptiveLendingPolicy changed = adaptive.with(40, 6, 50);

        assertThat(changed.getMaxLendingPeriodInDays()).isEqualTo(40);
        assertThat(changed.lendingPeriodInDays(List.of())).isEqualTo(40);
        assertThat(changed.lendingPeriodInDays(List.of(activeOnTime(), activeOnTime(), activeOnTime()))).isEqualTo(7);
        assertThat(changed.getMaxActiveLendings()).isEqualTo(6);
        assertThat(changed.getFineValuePerDayInCents()).isEqualTo(50);
        assertThat(changed.getPriority()).isEqualTo(25);
    }

    /** 3.5: the long period cannot be shorter than the standard one. */
    @Test
    void theConstraintsOfTheAdaptivePolicyStillHold() {
        assertThatThrownBy(() -> adaptive.with(14, 5, 200)).isInstanceOf(IllegalArgumentException.class);
    }
}
