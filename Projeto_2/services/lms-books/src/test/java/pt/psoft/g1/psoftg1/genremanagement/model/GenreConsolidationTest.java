package pt.psoft.g1.psoftg1.genremanagement.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/** Transparent-box tests of the RF1 Saga state machine kept by lms-books. */
class GenreConsolidationTest {

    private static final Instant REQUESTED = Instant.parse("2026-12-26T10:00:00Z");
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private static GenreConsolidation pending() {
        return new GenreConsolidation(UUID.randomUUID(), "Sci-Fi", "Ficção Científica", REQUESTED, TIMEOUT);
    }

    @Test
    void newSagaIsPendingWithDeadlineAfterTheTimeoutAndTrimmedNames() {
        GenreConsolidation saga = new GenreConsolidation(UUID.randomUUID(), "  Sci-Fi ", " Ficção ", REQUESTED,
                TIMEOUT);

        assertEquals(GenreConsolidationStatus.PENDING, saga.getStatus());
        assertTrue(saga.isPending());
        assertEquals("Sci-Fi", saga.getSourceGenre());
        assertEquals("Ficção", saga.getTargetGenre());
        assertEquals(REQUESTED.plusSeconds(60), saga.getDeadline());
        assertNull(saga.getFinishedAt());
        assertNull(saga.getBooksReclassified());
    }

    @Test
    void invalidRequestsAreRejected() {
        UUID id = UUID.randomUUID();
        assertThrows(NullPointerException.class,
                () -> new GenreConsolidation(null, "A", "B", REQUESTED, TIMEOUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, " ", "B", REQUESTED, TIMEOUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, "A", null, REQUESTED, TIMEOUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, "Romance", "romance", REQUESTED, TIMEOUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, "A", "B", REQUESTED, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, "A", "B", REQUESTED, Duration.ofSeconds(-1)));
        assertThrows(IllegalArgumentException.class,
                () -> new GenreConsolidation(id, "A", "B", REQUESTED, null));
    }

    @Test
    void sagaIsOverdueOnlyAfterTheDeadlineAndWhilePending() {
        GenreConsolidation saga = pending();
        Instant deadline = saga.getDeadline();

        assertFalse(saga.isOverdue(deadline.minusMillis(1)));
        assertFalse(saga.isOverdue(deadline));
        assertTrue(saga.isOverdue(deadline.plusMillis(1)));

        saga.complete(1, 1, deadline.minusSeconds(1));
        assertFalse(saga.isOverdue(deadline.plusSeconds(10)));
    }

    @Test
    void completeRecordsTheCountsOfBothParticipants() {
        GenreConsolidation saga = pending();
        Instant now = REQUESTED.plusSeconds(2);

        saga.complete(4, 12, now);

        assertEquals(GenreConsolidationStatus.COMPLETED, saga.getStatus());
        assertFalse(saga.isPending());
        assertEquals(4, saga.getBooksReclassified());
        assertEquals(12, saga.getReadersUpdated());
        assertEquals(now, saga.getFinishedAt());
        assertNull(saga.getFailureReason());
    }

    @Test
    void negativeCountsAreStoredAsZero() {
        GenreConsolidation saga = pending();

        saga.complete(-3, -1, REQUESTED);

        assertEquals(0, saga.getBooksReclassified());
        assertEquals(0, saga.getReadersUpdated());
    }

    @Test
    void failKeepsTheReasonOrUsesADefault() {
        GenreConsolidation withReason = pending();
        withReason.fail("Target genre unknown", REQUESTED);
        assertEquals(GenreConsolidationStatus.FAILED, withReason.getStatus());
        assertEquals("Target genre unknown", withReason.getFailureReason());
        assertEquals(REQUESTED, withReason.getFinishedAt());

        GenreConsolidation blank = pending();
        blank.fail("  ", REQUESTED);
        assertEquals("Refused by lms-readers", blank.getFailureReason());

        GenreConsolidation none = pending();
        none.fail(null, REQUESTED);
        assertEquals("Refused by lms-readers", none.getFailureReason());
    }

    @Test
    void cancelRecordsTheReason() {
        GenreConsolidation saga = pending();
        Instant now = REQUESTED.plusSeconds(61);

        saga.cancel("SAGA_TIMEOUT", now);

        assertEquals(GenreConsolidationStatus.CANCELLED, saga.getStatus());
        assertEquals("SAGA_TIMEOUT", saga.getFailureReason());
        assertEquals(now, saga.getFinishedAt());
    }

    @Test
    void longReasonsAreTruncatedTo500Characters() {
        GenreConsolidation saga = pending();
        saga.cancel("x".repeat(600), REQUESTED);
        assertEquals(500, saga.getFailureReason().length());

        GenreConsolidation exact = pending();
        exact.cancel("y".repeat(500), REQUESTED);
        assertEquals(500, exact.getFailureReason().length());
    }

    @Test
    void finishedSagasCannotChangeState() {
        GenreConsolidation completed = pending();
        completed.complete(1, 1, REQUESTED);
        assertThrows(IllegalStateException.class, () -> completed.fail("late", REQUESTED));
        assertThrows(IllegalStateException.class, () -> completed.cancel("late", REQUESTED));
        assertThrows(IllegalStateException.class, () -> completed.complete(1, 1, REQUESTED));

        GenreConsolidation cancelled = pending();
        cancelled.cancel("SAGA_TIMEOUT", REQUESTED);
        assertThrows(IllegalStateException.class, () -> cancelled.complete(1, 1, REQUESTED));
        assertEquals(GenreConsolidationStatus.CANCELLED, cancelled.getStatus());

        GenreConsolidation failed = pending();
        failed.fail("no", REQUESTED);
        assertThrows(IllegalStateException.class, () -> failed.cancel("SAGA_TIMEOUT", REQUESTED));
    }

    @Test
    void finishingWithoutTheTimeLeavesTheSagaPending() {
        GenreConsolidation saga = pending();
        assertThrows(NullPointerException.class, () -> saga.complete(1, 1, null));
        assertThrows(NullPointerException.class, () -> saga.fail("no", null));
        assertThrows(NullPointerException.class, () -> saga.cancel("SAGA_TIMEOUT", null));
        assertTrue(saga.isPending());
        assertNull(saga.getBooksReclassified());
        assertNull(saga.getFailureReason());
    }
}
