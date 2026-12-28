package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOnTime;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOverdue;

/** Section 2 of the Lending Policies Specification, with the defaults of section 5 (3 / 15 / 2 / 15 / 200). */
class StandardLendingPolicyTest {

    private final StandardLendingPolicy policy = new StandardLendingPolicy(3, 15, 2, 15, 200);

    @Test
    void identifiesItself() {
        assertThat(policy.getName()).isEqualTo("STANDARD");
        assertThat(policy.getFineValuePerDayInCents()).isEqualTo(200);
        assertThat(policy.describe()).contains("STANDARD", "maxActive=3", "period=15d", "maxRenewals=2",
                "renewalPeriod=15d");
    }

    @Test
    void lendsBelowTheMaximum() {
        assertThatCode(() -> policy.validateCanLend(List.of(), TODAY)).doesNotThrowAnyException();
        assertThatCode(() -> policy.validateCanLend(List.of(activeOnTime(), activeOnTime()), TODAY))
                .doesNotThrowAnyException();
    }

    @Test
    void refusesAtTheMaximum() {
        List<Lending> three = List.of(activeOnTime(), activeOnTime(), activeOnTime());

        assertThatThrownBy(() -> policy.validateCanLend(three, TODAY)).isInstanceOf(LendingForbiddenException.class)
                .hasMessageContaining("maximum");
    }

    @Test
    void refusesWithAnOverdueLending() {
        assertThatThrownBy(() -> policy.validateCanLend(List.of(activeOverdue(1)), TODAY))
                .isInstanceOf(LendingForbiddenException.class).hasMessageContaining("due date");
    }

    @Test
    void theLendingPeriodIsFixed() {
        assertThat(policy.lendingPeriodInDays(List.of())).isEqualTo(15);
        assertThat(policy.lendingPeriodInDays(List.of(activeOnTime(), activeOnTime()))).isEqualTo(15);
    }

    @Test
    void renewsAnActiveLendingOnTime() {
        Lending lending = activeOnTime();

        assertThatCode(() -> policy.validateCanRenew(lending, List.of(lending), TODAY)).doesNotThrowAnyException();
        assertThat(policy.renewalPeriodInDays(lending, List.of(lending))).isEqualTo(15);
    }

    @Test
    void refusesToRenewAnOverdueLending() {
        Lending lending = activeOverdue(1);

        assertThatThrownBy(() -> policy.validateCanRenew(lending, List.of(lending), TODAY))
                .isInstanceOf(LendingForbiddenException.class).hasMessageContaining("overdue");
    }

    @Test
    void refusesToRenewWhenAnotherLendingIsOverdue() {
        Lending lending = activeOnTime();

        assertThatThrownBy(() -> policy.validateCanRenew(lending, List.of(lending, activeOverdue(2)), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void refusesToRenewAnEndedLending() {
        Lending lending = activeOnTime();
        lending.markReturned(0, null, TODAY);

        assertThatThrownBy(() -> policy.validateCanRenew(lending, List.of(), TODAY))
                .isInstanceOf(LendingForbiddenException.class).hasMessageContaining("ended");
    }

    @Test
    void allowsUpToMaxRenewals() {
        Lending lending = activeOnTime();
        lending.renew(15, 0, TODAY);

        assertThatCode(() -> policy.validateCanRenew(lending, List.of(lending), TODAY)).doesNotThrowAnyException();

        lending.renew(15, 0, TODAY);

        assertThatThrownBy(() -> policy.validateCanRenew(lending, List.of(lending), TODAY))
                .isInstanceOf(LendingForbiddenException.class).hasMessageContaining("renewals");
    }

    @Test
    void refusesANullLending() {
        assertThatThrownBy(() -> policy.validateCanRenew(null, List.of(), TODAY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsTheSmallestValidParameters() {
        StandardLendingPolicy smallest = new StandardLendingPolicy(1, 1, 0, 1, 0);

        assertThat(smallest.lendingPeriodInDays(List.of())).isEqualTo(1);
        assertThatThrownBy(() -> smallest.validateCanLend(List.of(activeOnTime()), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void refusesInvalidParameters() {
        assertThatThrownBy(() -> new StandardLendingPolicy(0, 15, 2, 15, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StandardLendingPolicy(3, 0, 2, 15, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StandardLendingPolicy(3, 15, -1, 15, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StandardLendingPolicy(3, 15, 2, 0, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StandardLendingPolicy(3, 15, 2, 15, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
