package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOnTime;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.activeOverdue;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.returned;

/** Section 4 of the specification with the defaults of section 5: 6 months, 3 completed lendings, 80 % on time. */
class LendingPolicyResolverTest {

    private final StandardLendingPolicy standard = new StandardLendingPolicy(3, 15, 2, 15, 200);
    private final AdaptiveLendingPolicy adaptive = new AdaptiveLendingPolicy(5, 1, 2, 30, 15, 7, 2, 200);
    private final LendingPolicyResolver resolver = new LendingPolicyResolver(standard, adaptive, 6, 3, 80.0);

    /** onTime lendings returned on time and late ones returned one day late, all within the history period. */
    private static List<Lending> history(int onTime, int late) {
        List<Lending> lendings = new ArrayList<>();
        for (int i = 0; i < onTime; i++) {
            lendings.add(returned(TODAY.minusMonths(2), 15, 0));
        }
        for (int i = 0; i < late; i++) {
            lendings.add(returned(TODAY.minusMonths(2), 15, 1));
        }
        return lendings;
    }

    @Test
    void aNewReaderGetsTheStandardPolicy() {
        assertThat(resolver.resolve(List.of(), TODAY)).isSameAs(standard);
    }

    @Test
    void threeLendingsOnTimeGiveTheAdaptivePolicy() {
        assertThat(resolver.resolve(history(3, 0), TODAY)).isSameAs(adaptive);
    }

    @Test
    void twoCompletedLendingsAreNotEnough() {
        assertThat(resolver.resolve(history(2, 0), TODAY)).isSameAs(standard);
    }

    /** 4 on time out of 5 is exactly 80 %: the minimum is inclusive. */
    @Test
    void exactlyTheMinimumRatioQualifies() {
        assertThat(resolver.resolve(history(4, 1), TODAY)).isSameAs(adaptive);
    }

    /** 3 on time out of 4 is 75 %. */
    @Test
    void belowTheMinimumRatioDoesNotQualify() {
        assertThat(resolver.resolve(history(3, 1), TODAY)).isSameAs(standard);
    }

    @Test
    void anOverdueLendingAlwaysGivesTheStandardPolicy() {
        List<Lending> lendings = history(5, 0);
        lendings.add(activeOverdue(1));

        assertThat(resolver.resolve(lendings, TODAY)).isSameAs(standard);
    }

    @Test
    void activeLendingsOnTimeDoNotCountAsCompleted() {
        List<Lending> lendings = history(2, 0);
        lendings.add(activeOnTime());
        lendings.add(activeOnTime());

        assertThat(resolver.resolve(lendings, TODAY)).isSameAs(standard);

        lendings.add(returned(TODAY.minusMonths(1), 15, 0));
        assertThat(resolver.resolve(lendings, TODAY)).isSameAs(adaptive);
    }

    /** The history period counts from the return date: returned exactly 6 months ago counts, a day earlier does not. */
    @Test
    void onlyLendingsReturnedWithinTheHistoryPeriodCount() {
        List<Lending> lendings = history(2, 0);
        Lending atTheCutoff = returned(TODAY.minusMonths(6).minusDays(15), 15, 0);
        assertThat(atTheCutoff.getReturnedDate()).isEqualTo(TODAY.minusMonths(6));
        lendings.add(atTheCutoff);

        assertThat(resolver.resolve(lendings, TODAY)).isSameAs(adaptive);

        List<Lending> older = history(2, 0);
        older.add(returned(TODAY.minusMonths(6).minusDays(16), 15, 0));

        assertThat(resolver.resolve(older, TODAY)).isSameAs(standard);
    }

    /** Highest priority first, as the administration API of P1 lists them. */
    @Test
    void exposesBothPolicies() {
        assertThat(resolver.policies()).containsExactly(adaptive, standard);
        assertThat(resolver.standard()).isSameAs(standard);
        assertThat(resolver.adaptive()).isSameAs(adaptive);
    }

    @Test
    void theApplicableDynamicPolicyWithTheHighestPriorityComesFirst() {
        DynamicLendingPolicy low = dynamic("LOW", 1, null);
        DynamicLendingPolicy high = dynamic("HIGH", 90, null);
        DynamicLendingPolicy law = dynamic("LAW", 99, "Direito");
        LendingPolicyResolver current = resolver.with(standard, adaptive, List.of(low, law, high));

        assertThat(current.resolve(new LendingRequestContext("ana", "Ana", "Infantil"), history(3, 0), TODAY))
                .isSameAs(high);
        assertThat(current.resolve(new LendingRequestContext("ana", "Ana", "Direito"), List.of(), TODAY))
                .isSameAs(law);
        assertThat(current.policies()).containsExactly(law, high, adaptive, standard, low);
    }

    @Test
    void dynamicPoliciesWithTheSamePriorityAreOrderedByName() {
        DynamicLendingPolicy a = dynamic("A", 90, null);
        DynamicLendingPolicy b = dynamic("B", 90, null);

        assertThat(resolver.with(standard, adaptive, List.of(b, a))
                .resolve(new LendingRequestContext("ana", "Ana", "Infantil"), List.of(), TODAY)).isSameAs(a);
    }

    /** Only the active lendings count for the criteria, not the ones already returned. */
    @Test
    void withoutAnApplicableDynamicPolicyTheRulesOfSection4Hold() {
        DynamicLendingPolicy busy = new DynamicLendingPolicy("BUSY", null, 5, 5, 0, 90,
                new DynamicLendingPolicy.Criteria(2, null, null, null));
        LendingPolicyResolver current = resolver.with(standard, adaptive, List.of(busy));
        LendingRequestContext ana = new LendingRequestContext("ana", "Ana", "Infantil");

        assertThat(current.resolve(ana, history(3, 0), TODAY)).isSameAs(adaptive);
        assertThat(current.resolve(ana, List.of(activeOnTime()), TODAY)).isSameAs(standard);
        assertThat(current.resolve(ana, List.of(activeOnTime(), activeOnTime()), TODAY)).isSameAs(busy);
    }

    private static DynamicLendingPolicy dynamic(String name, int priority, String genre) {
        return new DynamicLendingPolicy(name, null, 45, 9, 0, priority,
                new DynamicLendingPolicy.Criteria(null, null, null, genre));
    }

    @Test
    void refusesInvalidParameters() {
        assertThatThrownBy(() -> new LendingPolicyResolver(null, adaptive, 6, 3, 80.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicyResolver(standard, null, 6, 3, 80.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicyResolver(standard, adaptive, 0, 3, 80.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicyResolver(standard, adaptive, 6, 0, 80.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicyResolver(standard, adaptive, 6, 3, -0.1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicyResolver(standard, adaptive, 6, 3, 100.1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsTheRatioBoundaries() {
        LendingPolicyResolver anyRatio = new LendingPolicyResolver(standard, adaptive, 1, 1, 0.0);
        LendingPolicyResolver allOnTime = new LendingPolicyResolver(standard, adaptive, 1, 1, 100.0);
        List<Lending> oneLate = List.of(returned(TODAY.minusDays(20), 15, 1));
        List<Lending> oneOnTime = List.of(returned(TODAY.minusDays(20), 15, 0));

        assertThat(anyRatio.resolve(oneLate, TODAY)).isSameAs(adaptive);
        assertThat(allOnTime.resolve(oneLate, TODAY)).isSameAs(standard);
        assertThat(allOnTime.resolve(oneOnTime, TODAY)).isSameAs(adaptive);
    }
}
