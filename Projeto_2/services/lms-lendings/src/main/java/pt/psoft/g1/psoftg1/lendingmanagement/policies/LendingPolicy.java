package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;

/**
 * Strategy of the Lending Policies Specification v1.0 (P1, kept in P2). A new policy is a new implementation plus a
 * rule in {@link LendingPolicyResolver}; the lending service does not change.
 *
 * <p>The policies only depend on the reader's lendings, which all live in this service, so they never call another
 * service.
 */
public interface LendingPolicy {

    String getName();

    /** Throws LendingForbiddenException when the reader may not start a new lending. */
    void validateCanLend(List<Lending> activeLendings, LocalDate today);

    /** Lending period of a new lending, given the active lendings before it starts. */
    int lendingPeriodInDays(List<Lending> activeLendings);

    /** Throws LendingForbiddenException when the lending may not be renewed. activeLendings includes it. */
    void validateCanRenew(Lending lending, List<Lending> activeLendings, LocalDate today);

    /** Days added to the limit date by a renewal. activeLendings includes the lending being renewed. */
    int renewalPeriodInDays(Lending lending, List<Lending> activeLendings);

    int getFineValuePerDayInCents();

    /** Longest period the policy gives; the administration API shows and changes it as "duration". */
    int getMaxLendingPeriodInDays();

    int getMaxActiveLendings();

    /** Order in the administration API (as in P1) and, between dynamic policies, which one applies. */
    int getPriority();

    /** Parameters as configured, for the logs and the documentation of the evaluation. */
    String describe();
}
