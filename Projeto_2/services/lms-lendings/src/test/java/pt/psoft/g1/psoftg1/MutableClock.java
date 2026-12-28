package pt.psoft.g1.psoftg1;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Clock the integration tests move forward, so the date rules (overdue, fines) run without waiting. */
public class MutableClock extends Clock {

    private Instant instant;

    public MutableClock(LocalDate today) {
        set(today);
    }

    public final void set(LocalDate today) {
        this.instant = today.atTime(12, 0).toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
