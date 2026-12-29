package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;

import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requireNotNegative;
import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requirePositive;

/**
 * Section 3 of the specification: the lending period shrinks as the reader holds more books. A renewal (3.6) gets the
 * period that a new lending would get with the reader's other active lendings, so the renewed lending keeps satisfying
 * the policy. maxRenewals is not in the specification; it is the limit of P1.
 */
public class AdaptiveLendingPolicy implements LendingPolicy {

    public static final String NAME = "ADAPTIVE";
    static final int PRIORITY = 25;

    private final int maxActiveLendings;
    private final int firstThreshold;
    private final int secondThreshold;
    private final int longPeriod;
    private final int standardPeriod;
    private final int shortPeriod;
    private final int maxRenewals;
    private final int fineValuePerDayInCents;

    @SuppressWarnings("java:S107")
    public AdaptiveLendingPolicy(int maxActiveLendings, int firstThreshold, int secondThreshold, int longPeriod,
            int standardPeriod, int shortPeriod, int maxRenewals, int fineValuePerDayInCents) {
        // 3.5: 0 < FirstThreshold < SecondThreshold < MaxActiveLendings
        requirePositive(firstThreshold, "FirstThreshold");
        if (secondThreshold <= firstThreshold) {
            throw new IllegalArgumentException("SecondThreshold must be greater than FirstThreshold");
        }
        if (maxActiveLendings <= secondThreshold) {
            throw new IllegalArgumentException("MaxActiveLendings must be greater than SecondThreshold");
        }
        // 3.5: LongPeriod > StandardPeriod > ShortPeriod > 0
        requirePositive(shortPeriod, "ShortPeriod");
        if (standardPeriod <= shortPeriod) {
            throw new IllegalArgumentException("StandardPeriod must be greater than ShortPeriod");
        }
        if (longPeriod <= standardPeriod) {
            throw new IllegalArgumentException("LongPeriod must be greater than StandardPeriod");
        }
        requireNotNegative(maxRenewals, "MaxRenewals");
        requireNotNegative(fineValuePerDayInCents, "FineValuePerDayInCents");
        this.maxActiveLendings = maxActiveLendings;
        this.firstThreshold = firstThreshold;
        this.secondThreshold = secondThreshold;
        this.longPeriod = longPeriod;
        this.standardPeriod = standardPeriod;
        this.shortPeriod = shortPeriod;
        this.maxRenewals = maxRenewals;
        this.fineValuePerDayInCents = fineValuePerDayInCents;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public void validateCanLend(List<Lending> activeLendings, LocalDate today) {
        PolicyRules.refuseWhenAnyOverdue(activeLendings, today);
        PolicyRules.refuseWhenAtMaximum(activeLendings, maxActiveLendings);
    }

    @Override
    public int lendingPeriodInDays(List<Lending> activeLendings) {
        return periodFor(activeLendings.size());
    }

    @Override
    public void validateCanRenew(Lending lending, List<Lending> activeLendings, LocalDate today) {
        PolicyRules.refuseRenewal(lending, activeLendings, today, maxRenewals);
    }

    @Override
    public int renewalPeriodInDays(Lending lending, List<Lending> activeLendings) {
        long others = activeLendings.stream()
                .filter(active -> !active.getLendingNumber().equals(lending.getLendingNumber()))
                .count();
        return periodFor((int) others);
    }

    /** 3.2 to 3.4. */
    int periodFor(int activeCount) {
        if (activeCount < firstThreshold) {
            return longPeriod;
        }
        if (activeCount < secondThreshold) {
            return standardPeriod;
        }
        return shortPeriod;
    }

    @Override
    public int getFineValuePerDayInCents() {
        return fineValuePerDayInCents;
    }

    @Override
    public int getMaxLendingPeriodInDays() {
        return longPeriod;
    }

    @Override
    public int getMaxActiveLendings() {
        return maxActiveLendings;
    }

    @Override
    public int getPriority() {
        return PRIORITY;
    }

    /** As in P1, the period changed while the system runs is LongPeriod. The constraints of 3.5 still hold. */
    public AdaptiveLendingPolicy with(int newLongPeriod, int newMaxActiveLendings, int newFineInCents) {
        return new AdaptiveLendingPolicy(newMaxActiveLendings, firstThreshold, secondThreshold, newLongPeriod,
                standardPeriod, shortPeriod, maxRenewals, newFineInCents);
    }

    @Override
    public String describe() {
        return NAME + "(maxActive=" + maxActiveLendings + ", thresholds=" + firstThreshold + "/" + secondThreshold
                + ", periods=" + longPeriod + "/" + standardPeriod + "/" + shortPeriod + "d, maxRenewals="
                + maxRenewals + ")";
    }
}
