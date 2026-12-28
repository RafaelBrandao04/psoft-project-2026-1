package pt.psoft.g1.psoftg1.lendingmanagement.model;

import java.time.LocalDate;

/** Builds lendings for the unit tests. Every lending starts with version 0 (not persisted). */
public final class TestLendings {

    public static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    public static final int FINE = 200;

    private static int sequential = 1;

    private TestLendings() {
    }

    /** Active lending that started on startDate with the given period. */
    public static Lending active(LocalDate startDate, int periodDays) {
        return Lending.start(new LendingNumber(startDate.getYear(), sequential++), "2026/1", "9782826012092",
                "COPY-9782826012092-01", "O Principezinho", "Infantil", startDate, periodDays, FINE, "STANDARD");
    }

    /** Active lending that is not overdue on TODAY (limit date in the future). */
    public static Lending activeOnTime() {
        return active(TODAY.minusDays(1), 15);
    }

    /** Active lending whose limit date passed daysOverdue days before TODAY. */
    public static Lending activeOverdue(int daysOverdue) {
        return active(TODAY.minusDays(15 + daysOverdue), 15);
    }

    /** Lending returned delayDays after its limit date (0 means on time). */
    public static Lending returned(LocalDate startDate, int periodDays, int delayDays) {
        Lending lending = active(startDate, periodDays);
        lending.markReturned(0, null, startDate.plusDays(periodDays + delayDays));
        return lending;
    }
}
