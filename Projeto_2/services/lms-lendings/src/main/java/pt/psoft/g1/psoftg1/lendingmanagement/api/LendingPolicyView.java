package pt.psoft.g1.psoftg1.lendingmanagement.api;

import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicy;

/** Representation of P1. */
public record LendingPolicyView(String policyName, String description, int durationInDays,
        int maxSimultaneousLendings, int fineValuePerDayInCents, int priority) {

    static LendingPolicyView from(LendingPolicy policy) {
        return new LendingPolicyView(policy.getName(), policy.describe(), policy.getMaxLendingPeriodInDays(),
                policy.getMaxActiveLendings(), policy.getFineValuePerDayInCents(), policy.getPriority());
    }
}
