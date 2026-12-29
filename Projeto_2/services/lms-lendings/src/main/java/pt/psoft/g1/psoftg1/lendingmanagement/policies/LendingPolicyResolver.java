package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingOutcome;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requirePositive;

/**
 * Section 4 of the specification: which policy applies to the reader. It is asked again for every new lending and every
 * renewal (4.3), with the reader's lendings of this service. The dynamic policies of P1 come first.
 */
public class LendingPolicyResolver {

    private final StandardLendingPolicy standard;
    private final AdaptiveLendingPolicy adaptive;
    private final List<DynamicLendingPolicy> dynamic;
    private final int historyPeriodMonths;
    private final int minCompletedLendings;
    private final double minOnTimeRatio;

    /** By name between equals, so every replica chooses the same policy. */
    private static final Comparator<LendingPolicy> BY_PRIORITY = Comparator.comparingInt(LendingPolicy::getPriority)
            .reversed().thenComparing(LendingPolicy::getName);

    public LendingPolicyResolver(StandardLendingPolicy standard, AdaptiveLendingPolicy adaptive,
            int historyPeriodMonths, int minCompletedLendings, double minOnTimeRatio) {
        this(standard, adaptive, List.of(), historyPeriodMonths, minCompletedLendings, minOnTimeRatio);
    }

    private LendingPolicyResolver(StandardLendingPolicy standard, AdaptiveLendingPolicy adaptive,
            List<DynamicLendingPolicy> dynamic, int historyPeriodMonths, int minCompletedLendings,
            double minOnTimeRatio) {
        if (standard == null || adaptive == null) {
            throw new IllegalArgumentException("Both the Standard and the Adaptive policies are required");
        }
        requirePositive(historyPeriodMonths, "HistoryPeriod");
        requirePositive(minCompletedLendings, "MinCompletedLendings");
        if (minOnTimeRatio < 0.0 || minOnTimeRatio > 100.0) {
            throw new IllegalArgumentException("MinOnTimeRatio must be between 0 and 100");
        }
        this.standard = standard;
        this.adaptive = adaptive;
        this.dynamic = dynamic.stream().sorted(BY_PRIORITY).toList();
        this.historyPeriodMonths = historyPeriodMonths;
        this.minCompletedLendings = minCompletedLendings;
        this.minOnTimeRatio = minOnTimeRatio;
    }

    /** The same selection rules with the policies as they are now. */
    public LendingPolicyResolver with(StandardLendingPolicy currentStandard, AdaptiveLendingPolicy currentAdaptive,
            List<DynamicLendingPolicy> currentDynamic) {
        return new LendingPolicyResolver(currentStandard, currentAdaptive, currentDynamic, historyPeriodMonths,
                minCompletedLendings, minOnTimeRatio);
    }

    /** The dynamic policy with the highest priority that applies to the request, or the one of section 4. */
    public LendingPolicy resolve(LendingRequestContext context, List<Lending> readerLendings, LocalDate today) {
        int activeCount = (int) readerLendings.stream().filter(Lending::isActive).count();
        for (DynamicLendingPolicy policy : dynamic) {
            if (policy.appliesTo(context, activeCount)) {
                return policy;
            }
        }
        return resolve(readerLendings, today);
    }

    /**
     * 4.1: Standard by default. 4.2: Adaptive when, in the previous HistoryPeriod months, the reader completed at least
     * MinCompletedLendings lendings, returned at least MinOnTimeRatio % of them on time and has no overdue lending.
     *
     * @param readerLendings every lending of the reader (active and ended)
     */
    public LendingPolicy resolve(List<Lending> readerLendings, LocalDate today) {
        return qualifiesForAdaptive(readerLendings, today) ? adaptive : standard;
    }

    boolean qualifiesForAdaptive(List<Lending> readerLendings, LocalDate today) {
        LocalDate cutoff = today.minusMonths(historyPeriodMonths);
        int completed = 0;
        int onTime = 0;
        for (Lending lending : readerLendings) {
            if (lending.isOverdue(today)) {
                return false; // 4.2.3
            }
            if (lending.getOutcome() == LendingOutcome.RETURNED && !lending.getReturnedDate().isBefore(cutoff)) {
                completed++;
                if (lending.wasReturnedOnTime()) {
                    onTime++;
                }
            }
        }
        if (completed < minCompletedLendings) {
            return false; // 4.2.1
        }
        return onTime * 100.0 / completed >= minOnTimeRatio; // 4.2.2
    }

    public StandardLendingPolicy standard() {
        return standard;
    }

    public AdaptiveLendingPolicy adaptive() {
        return adaptive;
    }

    /** Highest priority first. */
    public List<LendingPolicy> policies() {
        return Stream.concat(dynamic.stream(), Stream.of(standard, adaptive)).sorted(BY_PRIORITY).toList();
    }
}
