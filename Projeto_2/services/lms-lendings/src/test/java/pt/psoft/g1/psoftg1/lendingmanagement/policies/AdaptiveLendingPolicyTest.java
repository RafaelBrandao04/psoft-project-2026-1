package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOnTime;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOverdue;

/**
 * Section 3 of the Lending Policies Specification with the defaults of section 5: MaxActiveLendings 5, thresholds 1 / 2,
 * periods 30 / 15 / 7 days.
 */
class AdaptiveLendingPolicyTest {

    private final AdaptiveLendingPolicy policy = new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 7, 2, 200);

    private static List<Lending> activeLendings(int count) {
        List<Lending> lendings = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            lendings.add(activeOnTime());
        }
        return lendings;
    }

    @Test
    void identifiesItself() {
        assertThat(policy.getName()).isEqualTo("ADAPTIVE");
        assertThat(policy.getFineValuePerDayInCents()).isEqualTo(200);
        assertThat(policy.describe()).contains("ADAPTIVE", "maxActive=5", "thresholds=1/2", "periods=30/15/7d",
                "maxRenewals=2");
    }

    /** 3.2 to 3.4, at both sides of each threshold. */
    @ParameterizedTest
    @CsvSource({"0,30", "1,15", "2,7", "3,7", "4,7"})
    void thePeriodShrinksWithTheActiveLendings(int active, int expectedDays) {
        assertThat(policy.lendingPeriodInDays(activeLendings(active))).isEqualTo(expectedDays);
    }

    @Test
    void lendsUpToTheMaximum() {
        assertThatCode(() -> policy.validateCanLend(activeLendings(4), TODAY)).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.validateCanLend(activeLendings(5), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void refusesWithAnOverdueLending() {
        assertThatThrownBy(() -> policy.validateCanLend(List.of(activeOverdue(1)), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    /** 3.6: the renewal gets the period a new lending would get with the reader's other active lendings. */
    @Test
    void theRenewalPeriodIgnoresTheLendingBeingRenewed() {
        Lending renewed = activeOnTime();

        assertThat(policy.renewalPeriodInDays(renewed, List.of(renewed))).isEqualTo(30);

        List<Lending> withOneOther = List.of(renewed, activeOnTime());
        assertThat(policy.renewalPeriodInDays(renewed, withOneOther)).isEqualTo(15);

        List<Lending> withTwoOthers = List.of(renewed, activeOnTime(), activeOnTime());
        assertThat(policy.renewalPeriodInDays(renewed, withTwoOthers)).isEqualTo(7);
    }

    @Test
    void renewalRulesAreTheSharedOnes() {
        Lending lending = activeOnTime();
        assertThatCode(() -> policy.validateCanRenew(lending, List.of(lending), TODAY)).doesNotThrowAnyException();

        Lending overdue = activeOverdue(1);
        assertThatThrownBy(() -> policy.validateCanRenew(overdue, List.of(overdue), TODAY))
                .isInstanceOf(LendingForbiddenException.class);

        lending.renew(7, 0, TODAY);
        lending.renew(7, 0, TODAY);
        assertThatThrownBy(() -> policy.validateCanRenew(lending, List.of(lending), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void acceptsTheTightestValidParameters() {
        AdaptiveLendingPolicy tight = new AdaptiveLendingPolicy(3, 1, 2, 3, 2, 1, 0, 0);

        assertThat(tight.periodFor(0)).isEqualTo(3);
        assertThat(tight.periodFor(1)).isEqualTo(2);
        assertThat(tight.periodFor(2)).isEqualTo(1);
    }

    /** 3.5: 0 < FirstThreshold < SecondThreshold < MaxActiveLendings and LongPeriod > StandardPeriod > ShortPeriod > 0. */
    @Test
    void refusesParametersThatBreakTheConstraints() {
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 0, 2, 30, 15, 7, 2, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 2, 2, 30, 15, 7, 2, 200))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("SecondThreshold");
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(2, 1, 2, 30, 15, 7, 2, 200))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("MaxActiveLendings");
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 0, 2, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 1, 2, 30, 7, 7, 2, 200))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("StandardPeriod");
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 1, 2, 15, 15, 7, 2, 200))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("LongPeriod");
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 7, -1, 200))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 7, 2, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
