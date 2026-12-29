package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.DynamicLendingPolicy.Criteria;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOnTime;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOverdue;

/** The policies created by the librarians (P1): when they apply and what they allow. */
class DynamicLendingPolicyTest {

    private static final LendingRequestContext ANA = new LendingRequestContext("ana.vip@mail.com", "Ana Silva",
            "Infantil");

    private static DynamicLendingPolicy policy(Criteria criteria) {
        return new DynamicLendingPolicy(" VIP ", null, 45, 2, 100, 50, criteria);
    }

    @Test
    void withoutCriteriaItAppliesToEveryLending() {
        LendingRequestContext unknown = new LendingRequestContext(null, null, null);

        assertThat(policy(null).appliesTo(ANA, 0)).isTrue();
        assertThat(policy(null).appliesTo(unknown, 9)).isTrue();
        assertThat(policy(new Criteria(null, null, " ", " ")).appliesTo(unknown, 0)).isTrue();
    }

    @Test
    void theLimitsOfActiveLendingsAreInclusive() {
        DynamicLendingPolicy policy = policy(new Criteria(1, 3, null, null));

        assertThat(policy.appliesTo(ANA, 0)).isFalse();
        assertThat(policy.appliesTo(ANA, 1)).isTrue();
        assertThat(policy.appliesTo(ANA, 3)).isTrue();
        assertThat(policy.appliesTo(ANA, 4)).isFalse();
    }

    @Test
    void theKeywordIsSearchedInTheUsernameAndInTheName() {
        assertThat(policy(new Criteria(null, null, "VIP", null)).appliesTo(ANA, 0)).isTrue();
        assertThat(policy(new Criteria(null, null, "silva", null)).appliesTo(ANA, 0)).isTrue();
        assertThat(policy(new Criteria(null, null, "professor", null)).appliesTo(ANA, 0)).isFalse();
        assertThat(policy(new Criteria(null, null, "vip", null))
                .appliesTo(new LendingRequestContext(null, null, "Infantil"), 0)).isFalse();
    }

    @Test
    void theGenreMustBeTheSameWhateverTheCase() {
        assertThat(policy(new Criteria(null, null, null, "INFANTIL")).appliesTo(ANA, 0)).isTrue();
        assertThat(policy(new Criteria(null, null, null, "Direito")).appliesTo(ANA, 0)).isFalse();
        assertThat(policy(new Criteria(null, null, null, "Direito"))
                .appliesTo(new LendingRequestContext("a", "b", null), 0)).isFalse();
    }

    @Test
    void lendsUpToItsMaximumAndNeverWithAnOverdueLending() {
        DynamicLendingPolicy policy = policy(null);

        assertThatCode(() -> policy.validateCanLend(List.of(activeOnTime()), TODAY)).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.validateCanLend(List.of(activeOnTime(), activeOnTime()), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
        assertThatThrownBy(() -> policy.validateCanLend(List.of(activeOverdue(1)), TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void renewsTwiceForItsOwnPeriod() {
        DynamicLendingPolicy policy = policy(null);
        Lending lending = activeOnTime();
        List<Lending> active = List.of(lending);

        for (int i = 0; i < DynamicLendingPolicy.MAX_RENEWALS; i++) {
            assertThatCode(() -> policy.validateCanRenew(lending, active, TODAY)).doesNotThrowAnyException();
            lending.renew(policy.renewalPeriodInDays(lending, active), lending.getVersion(), TODAY);
        }
        assertThatThrownBy(() -> policy.validateCanRenew(lending, active, TODAY))
                .isInstanceOf(LendingForbiddenException.class);
    }

    @Test
    void exposesItsParameters() {
        DynamicLendingPolicy policy = policy(null);

        assertThat(policy.getName()).isEqualTo("VIP");
        assertThat(policy.describe()).isEqualTo("VIP");
        assertThat(new DynamicLendingPolicy("VIP", " ", 45, 2, 100, 50, null).describe()).isEqualTo("VIP");
        assertThat(new DynamicLendingPolicy("VIP", "Long loans", 45, 2, 100, 50, null).describe())
                .isEqualTo("Long loans");
        assertThat(policy.lendingPeriodInDays(List.of())).isEqualTo(45);
        assertThat(policy.renewalPeriodInDays(activeOnTime(), List.of())).isEqualTo(45);
        assertThat(policy.getMaxLendingPeriodInDays()).isEqualTo(45);
        assertThat(policy.getMaxActiveLendings()).isEqualTo(2);
        assertThat(policy.getFineValuePerDayInCents()).isEqualTo(100);
        assertThat(policy.getPriority()).isEqualTo(50);
    }

    @Test
    void refusesInvalidParameters() {
        assertThatThrownBy(() -> new DynamicLendingPolicy(null, null, 1, 1, 0, 0, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Policy name is required");
        assertThatThrownBy(() -> new DynamicLendingPolicy(" ", null, 1, 1, 0, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DynamicLendingPolicy("X", null, 0, 1, 0, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DynamicLendingPolicy("X", null, 1, 0, 0, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DynamicLendingPolicy("X", null, 1, 1, -1, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> new DynamicLendingPolicy("X", null, 1, 1, 0, 0, null)).doesNotThrowAnyException();
    }
}
