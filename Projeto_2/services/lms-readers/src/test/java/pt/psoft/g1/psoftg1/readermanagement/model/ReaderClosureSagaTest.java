package pt.psoft.g1.psoftg1.readermanagement.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReaderClosureSagaTest {

    private static final Instant T0 = Instant.parse("2026-12-28T12:00:00Z");
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private ReaderClosureSaga newPendingSaga() {
        return new ReaderClosureSaga(UUID.randomUUID(), "2026/4", "reader4@mail.com", T0, TIMEOUT);
    }

    @Test
    void createsPendingSagaWithTrimmedFieldsAndDeadline() {
        UUID id = UUID.randomUUID();
        ReaderClosureSaga saga = new ReaderClosureSaga(id, " 2026/4 ", " reader4@mail.com ", T0, TIMEOUT);

        assertEquals(id, saga.getSagaId());
        assertEquals("2026/4", saga.getReaderNumber());
        assertEquals("reader4@mail.com", saga.getUsername());
        assertEquals(ReaderClosureSagaStatus.PENDING, saga.getStatus());
        assertEquals(T0, saga.getRequestedAt());
        assertEquals(T0.plus(TIMEOUT), saga.getDeadline());
        assertNull(saga.getFinishedAt());
        assertNull(saga.getFailureReason());
        assertFalse(saga.isLoansVerified());
        assertFalse(saga.isAccountDisabled());
        assertTrue(saga.isPending());
        assertFalse(saga.isReadyToComplete());
    }

    @Test
    void validatesConstructorArgumentsAndPositiveTimeout() {
        UUID id = UUID.randomUUID();
        assertThrows(NullPointerException.class, () -> new ReaderClosureSaga(null, "2026/4", "r@m.com", T0, TIMEOUT));
        assertThrows(IllegalArgumentException.class, () -> new ReaderClosureSaga(id, "  ", "r@m.com", T0, TIMEOUT));
        assertThrows(IllegalArgumentException.class, () -> new ReaderClosureSaga(id, null, "r@m.com", T0, TIMEOUT));
        assertThrows(IllegalArgumentException.class, () -> new ReaderClosureSaga(id, "2026/4", " ", T0, TIMEOUT));
        assertThrows(IllegalArgumentException.class, () -> new ReaderClosureSaga(id, "2026/4", null, T0, TIMEOUT));
        assertThrows(NullPointerException.class, () -> new ReaderClosureSaga(id, "2026/4", "r@m.com", null, TIMEOUT));
        assertThrows(IllegalArgumentException.class, () -> new ReaderClosureSaga(id, "2026/4", "r@m.com", T0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderClosureSaga(id, "2026/4", "r@m.com", T0, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderClosureSaga(id, "2026/4", "r@m.com", T0, Duration.ofSeconds(-1)));
    }

    @Test
    void completesOnlyAfterBothFanInConfirmationsInEitherOrder() {
        // Order A: loans verified -> account disabled
        ReaderClosureSaga sagaA = newPendingSaga();
        assertThrows(IllegalStateException.class, () -> sagaA.complete(T0.plusSeconds(1)));

        sagaA.markLoansVerified();
        assertTrue(sagaA.isLoansVerified());
        assertFalse(sagaA.isReadyToComplete());
        assertThrows(IllegalStateException.class, () -> sagaA.complete(T0.plusSeconds(2)));

        sagaA.markAccountDisabled();
        assertTrue(sagaA.isAccountDisabled());
        assertTrue(sagaA.isReadyToComplete());

        Instant done = T0.plusSeconds(3);
        sagaA.complete(done);
        assertEquals(ReaderClosureSagaStatus.COMPLETED, sagaA.getStatus());
        assertEquals(done, sagaA.getFinishedAt());
        assertNull(sagaA.getFailureReason());
        assertFalse(sagaA.isPending());
        assertFalse(sagaA.isReadyToComplete());

        // Order B: account disabled -> loans verified
        ReaderClosureSaga sagaB = newPendingSaga();
        sagaB.markAccountDisabled();
        assertFalse(sagaB.isReadyToComplete());
        assertThrows(IllegalStateException.class, () -> sagaB.complete(T0.plusSeconds(2)));

        sagaB.markLoansVerified();
        assertTrue(sagaB.isReadyToComplete());
        sagaB.complete(done);
        assertEquals(ReaderClosureSagaStatus.COMPLETED, sagaB.getStatus());
    }

    @Test
    void handlesRejectFailCancelWithDefaultsTruncationAndTerminalGuards() {
        String longReason = "x".repeat(600);

        ReaderClosureSaga rejected = newPendingSaga();
        rejected.reject("  ", T0.plusSeconds(1));
        assertEquals(ReaderClosureSagaStatus.REJECTED, rejected.getStatus());
        assertEquals("Reader has active loans", rejected.getFailureReason());
        assertThrows(IllegalStateException.class, () -> rejected.reject("again", T0.plusSeconds(2)));
        assertThrows(IllegalStateException.class, rejected::markLoansVerified);
        assertThrows(IllegalStateException.class, rejected::markAccountDisabled);

        ReaderClosureSaga rejectedCustom = newPendingSaga();
        rejectedCustom.reject(" 2 active loans ", T0.plusSeconds(1));
        assertEquals("2 active loans", rejectedCustom.getFailureReason());

        ReaderClosureSaga failed = newPendingSaga();
        failed.fail(null, T0.plusSeconds(1));
        assertEquals(ReaderClosureSagaStatus.FAILED, failed.getStatus());
        assertEquals("Failed in participant service", failed.getFailureReason());
        assertThrows(IllegalStateException.class, () -> failed.fail("again", T0.plusSeconds(2)));

        ReaderClosureSaga failedLong = newPendingSaga();
        failedLong.fail(longReason, T0.plusSeconds(1));
        assertEquals(500, failedLong.getFailureReason().length());

        ReaderClosureSaga cancelled = newPendingSaga();
        cancelled.cancel(" ", T0.plusSeconds(61));
        assertEquals(ReaderClosureSagaStatus.CANCELLED, cancelled.getStatus());
        assertEquals("SAGA_TIMEOUT", cancelled.getFailureReason());
        assertThrows(IllegalStateException.class, () -> cancelled.cancel("again", T0.plusSeconds(62)));
        assertThrows(IllegalStateException.class, () -> cancelled.complete(T0.plusSeconds(62)));

        ReaderClosureSaga nullNowSaga = newPendingSaga();
        assertThrows(NullPointerException.class, () -> nullNowSaga.cancel("TIMEOUT", null));
    }

    @Test
    void checksOverdueBoundaryCorrectly() {
        ReaderClosureSaga saga = newPendingSaga();
        assertFalse(saga.isOverdue(T0.plus(TIMEOUT).minusSeconds(1)));
        assertFalse(saga.isOverdue(T0.plus(TIMEOUT)));
        assertTrue(saga.isOverdue(T0.plus(TIMEOUT).plusMillis(1)));
        assertThrows(NullPointerException.class, () -> saga.isOverdue(null));

        saga.cancel("SAGA_TIMEOUT", T0.plus(TIMEOUT).plusSeconds(1));
        assertFalse(saga.isOverdue(T0.plus(TIMEOUT).plusSeconds(10)));
    }
}
