package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requireNotNegative;
import static pt.psoft.g1.psoftg1.lendingmanagement.policies.PolicyRules.requirePositive;

/**
 * Policy created by a librarian while the system runs (P1). It applies to the lendings that meet every criterion it
 * defines and comes before the Standard and the Adaptive policies; with several, the highest priority wins.
 */
public class DynamicLendingPolicy implements LendingPolicy {

    /** As in P1. */
    static final int MAX_RENEWALS = 2;

    private final String name;
    private final String description;
    private final int lendingPeriod;
    private final int maxActiveLendings;
    private final int fineValuePerDayInCents;
    private final int priority;
    private final Criteria criteria;

    /**
     * What a lending must meet; null (or blank) means any.
     *
     * @param minActiveLendings fewest active lendings of the reader, before the new one
     * @param maxActiveLendings most active lendings of the reader, before the new one
     * @param readerKeyword     text in the username or in the name of the reader
     * @param bookGenre         genre of the book
     */
    public record Criteria(Integer minActiveLendings, Integer maxActiveLendings, String readerKeyword,
            String bookGenre) {
    }

    public DynamicLendingPolicy(String name, String description, int lendingPeriod, int maxActiveLendings,
            int fineValuePerDayInCents, int priority, Criteria criteria) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Policy name is required");
        }
        requirePositive(lendingPeriod, "LendingPeriod");
        requirePositive(maxActiveLendings, "MaxActiveLendings");
        requireNotNegative(fineValuePerDayInCents, "FineValuePerDayInCents");
        this.name = name.trim();
        this.description = description == null || description.isBlank() ? this.name : description;
        this.lendingPeriod = lendingPeriod;
        this.maxActiveLendings = maxActiveLendings;
        this.fineValuePerDayInCents = fineValuePerDayInCents;
        this.priority = priority;
        this.criteria = criteria == null ? new Criteria(null, null, null, null) : criteria;
    }

    public boolean appliesTo(LendingRequestContext context, int activeCount) {
        if (criteria.minActiveLendings() != null && activeCount < criteria.minActiveLendings()) {
            return false;
        }
        if (criteria.maxActiveLendings() != null && activeCount > criteria.maxActiveLendings()) {
            return false;
        }
        String keyword = lower(criteria.readerKeyword());
        if (!keyword.isBlank() && !lower(context.username()).contains(keyword)
                && !lower(context.readerName()).contains(keyword)) {
            return false;
        }
        String genre = criteria.bookGenre();
        return genre == null || genre.isBlank() || genre.equalsIgnoreCase(context.bookGenre());
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    @Override
    public String getName() {
        return name;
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
        PolicyRules.refuseRenewal(lending, activeLendings, today, MAX_RENEWALS);
    }

    @Override
    public int renewalPeriodInDays(Lending lending, List<Lending> activeLendings) {
        return lendingPeriod;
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
    public int getFineValuePerDayInCents() {
        return fineValuePerDayInCents;
    }

    @Override
    public int getPriority() {
        return priority;
    }

    @Override
    public String describe() {
        return description;
    }
}
