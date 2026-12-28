package pt.psoft.g1.psoftg1.readermanagement.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReaderLendingTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 1);
    private static final LocalDate LIMIT = LocalDate.of(2026, 12, 15);

    @Test
    void activeLendingCountsDownToTheLimitDateAndThenAccumulatesTheFine() {
        ReaderLending lending = created(50);

        assertEquals(14, lending.daysUntilReturn(START));
        assertEquals(0, lending.daysUntilReturn(LIMIT));
        assertNull(lending.daysOverdue(LIMIT));
        assertNull(lending.fineValueInCents(LIMIT));

        assertNull(lending.daysUntilReturn(LIMIT.plusDays(1)));
        assertEquals(1, lending.daysOverdue(LIMIT.plusDays(1)));
        assertEquals(150, lending.fineValueInCents(LIMIT.plusDays(3)));
    }

    @Test
    void returnFreezesTheDelay() {
        ReaderLending lending = created(50);
        lending.registerReturn(LIMIT.plusDays(2));

        assertNull(lending.daysUntilReturn(START));
        assertEquals(2, lending.daysOverdue(LIMIT.plusDays(30)));
        assertEquals(100, lending.fineValueInCents(LIMIT.plusDays(30)));
    }

    @Test
    void lossFreezesTheDelayAndItsCompensationResumesTheLending() {
        ReaderLending lending = created(50);
        UUID sagaId = UUID.randomUUID();
        lending.registerLoss(sagaId, LIMIT.plusDays(2));

        assertEquals(sagaId, lending.getLossSagaId());
        assertNull(lending.daysUntilReturn(START));
        assertEquals(2, lending.daysOverdue(LIMIT.plusDays(30)));
        assertEquals(100, lending.fineValueInCents(LIMIT.plusDays(30)));

        lending.revertLoss();

        assertNull(lending.getLossSagaId());
        assertNull(lending.getLostDate());
        assertEquals(14, lending.daysUntilReturn(START));
        assertEquals(30, lending.daysOverdue(LIMIT.plusDays(30)));
    }

    @Test
    void renewalWinsEvenWhenItArrivesBeforeTheCreation() {
        ReaderLending lending = new ReaderLending("2026/1", "2026/4");
        lending.extendLimitTo(LIMIT.plusDays(14));
        lending.registerCreation("Os Maias", "9789720706386", "Romance", START, LIMIT, null);

        assertEquals(LIMIT.plusDays(14), lending.getLimitDate());
    }

    @Test
    void dailyFineIsLearnedFromAChargedFineOnlyWhenItIsUnknown() {
        ReaderLending unknown = created(null);
        assertNull(unknown.fineValueInCents(LIMIT.plusDays(2)));
        unknown.learnDailyFine(0, 2);
        unknown.learnDailyFine(100, 0);
        assertNull(unknown.getFinePerDayInCents());
        unknown.learnDailyFine(100, 2);
        assertEquals(150, unknown.fineValueInCents(LIMIT.plusDays(3)));

        ReaderLending known = created(20);
        known.learnDailyFine(100, 2);
        assertEquals(20, known.getFinePerDayInCents());
    }

    private static ReaderLending created(Integer finePerDay) {
        ReaderLending lending = new ReaderLending("2026/1", "2026/4");
        lending.registerCreation("Os Maias", "9789720706386", "Romance", START, LIMIT, finePerDay);
        return lending;
    }
}
