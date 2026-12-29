package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;

import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requireNotNegative;
import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requirePositive;

/** Section 2 of the specification. The parameters are checked when the policy is built (section 5.3). */
public class StandardLendingPolicy implements LendingPolicy {

    public static final String NAME = "STANDARD";
    static final int PRIORITY = 10;

    private final int maxActiveLendings;
    private final int lendingPeriod;
    private final int maxRenewals;
    private final int renewalPeriod;
    private final int fineValuePerDayInCents;

    public StandardLendingPolicy(int maxActiveLendings, int lendingPeriod, int maxRenewals, int renewalPeriod,
            int fineValuePerDayInCents) {
        requirePositive(maxActiveLendings, "MaxActiveLendings");
        requirePositive(lendingPeriod, "LendingPeriod");
        requireNotNegative(maxRenewals, "MaxRenewals");
        requirePositive(renewalPeriod, "RenewalPeriod");
        requireNotNegative(fineValuePerDayInCents, "FineValuePerDayInCents");
        this.maxActiveLendings = maxActiveLendings;
        this.lendingPeriod = lendingPeriod;
        this.maxRenewals = maxRenewals;
        this.renewalPeriod = renewalPeriod;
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
        return lendingPeriod;
    }

    @Override
    public void validateCanRenew(Lending lending, List<Lending> activeLendings, LocalDate today) {
        PolicyRules.refuseRenewal(lending, activeLendings, today, maxRenewals);
    }

    @Override
    public int renewalPeriodInDays(Lending lending, List<Lending> activeLendings) {
        return renewalPeriod;
    }

    @Override
    public int getFineValuePerDayInCents() {
        return fineValuePerDayInCents;
    }

    @Override
    public int getMaxLendingPeriodInDays() {
        return lendingPeriod;
    }

    @Override
    public int getMaxActiveLendings() {
        return maxActiveLendings;
    }

    @Override
    public int getPriority() {
        return PRIORITY;
    }

    /** The same policy with the parameters that can change while the system runs; the others stay as configured. */
    public StandardLendingPolicy with(int newLendingPeriod, int newMaxActiveLendings, int newFineInCents) {
        return new StandardLendingPolicy(newMaxActiveLendings, newLendingPeriod, maxRenewals, renewalPeriod,
                newFineInCents);
    }

    @Override
    public String describe() {
        return NAME + "(maxActive=" + maxActiveLendings + ", period=" + lendingPeriod + "d, maxRenewals="
                + maxRenewals + ", renewalPeriod=" + renewalPeriod + "d)";
    }
}
