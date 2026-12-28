package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingOutcome;

import java.time.LocalDate;
import java.util.List;

import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requirePositive;

/**
 * Section 4 of the specification: which policy applies to the reader. It is asked again for every new lending and every
 * renewal (4.3), with the reader's lendings of this service.
 */
public class LendingPolicyResolver {

    private final LendingPolicy standard;
    private final LendingPolicy adaptive;
    private final int historyPeriodMonths;
    private final int minCompletedLendings;
    private final double minOnTimeRatio;

    public LendingPolicyResolver(LendingPolicy standard, LendingPolicy adaptive, int historyPeriodMonths,
            int minCompletedLendings, double minOnTimeRatio) {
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
        this.historyPeriodMonths = historyPeriodMonths;
        this.minCompletedLendings = minCompletedLendings;
        this.minOnTimeRatio = minOnTimeRatio;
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

    public List<LendingPolicy> policies() {
        return List.of(standard, adaptive);
    }
}
