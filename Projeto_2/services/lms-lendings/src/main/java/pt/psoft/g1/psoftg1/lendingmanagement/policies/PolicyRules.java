package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;

/** Rules shared by the Standard and the Adaptive policies. */
final class PolicyRules {

    private PolicyRules() {
    }

    /** 2.4 / 3.7: a reader with any overdue lending cannot start a new lending. */
    static void refuseWhenAnyOverdue(List<Lending> activeLendings, LocalDate today) {
        for (Lending active : activeLendings) {
            if (active.isOverdue(today)) {
                throw new LendingForbiddenException("Reader has book(s) past their due date");
            }
        }
    }

    /** 2.1 / 3.1: at most maxActive active lendings, so a new one needs fewer than maxActive. */
    static void refuseWhenAtMaximum(List<Lending> activeLendings, int maxActive) {
        if (activeLendings.size() >= maxActive) {
            throw new LendingForbiddenException(
                    "Reader has reached the maximum number of simultaneous lendings (" + maxActive + ")");
        }
    }

    /**
     * 2.5 (and 3.6): an overdue lending cannot be renewed. As in P1, a reader with another overdue lending cannot renew
     * either, and the number of renewals is limited.
     */
    static void refuseRenewal(Lending lending, List<Lending> activeLendings, LocalDate today, int maxRenewals) {
        if (lending == null) {
            throw new IllegalArgumentException("Lending cannot be null");
        }
        if (!lending.isActive()) {
            throw new LendingForbiddenException("Cannot renew a lending that has already ended");
        }
        if (lending.isOverdue(today)) {
            throw new LendingForbiddenException("An overdue lending cannot be renewed");
        }
        refuseWhenAnyOverdue(activeLendings, today);
        if (lending.getRenewalCount() >= maxRenewals) {
            throw new LendingForbiddenException(
                    "Lending has reached the maximum number of renewals (" + maxRenewals + ")");
        }
    }

    static void requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be greater than 0");
        }
    }

    static void requireNotNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be greater than or equal to 0");
        }
    }
}
