package pt.psoft.g1.psoftg1.inventorymanagement.model;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookCopyTest {

    private static final String ISBN = "9782826012092";
    private static final Instant T1 = Instant.parse("2026-12-30T10:00:00Z");
    private static final Instant T2 = T1.plusMillis(5);
    private static final UUID SAGA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_SAGA = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void aNewCopyIsAvailableWithTheIdOfTheEventsCatalogue() {
        BookCopy copy = new BookCopy(ISBN, 7);
        assertThat(copy.getCopyId()).isEqualTo("COPY-9782826012092-07");
        assertThat(copy.getIsbn()).isEqualTo(ISBN);
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.AVAILABLE);
        assertThat(copy.getUpdatedAt()).isNotNull();
        assertThat(BookCopy.copyIdOf(ISBN, 123)).isEqualTo("COPY-9782826012092-123");
    }

    @Test
    void aCopyNeedsAnIsbnAndAPositiveSequence() {
        assertThatThrownBy(() -> new BookCopy(null, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BookCopy(" ", 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BookCopy(ISBN, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new BookCopy(ISBN, 1).getCopyId()).endsWith("-01");
    }

    @Test
    void lendingAndReturningMoveTheCopyBetweenAvailableAndLent() {
        BookCopy copy = new BookCopy(ISBN, 1);
        assertThat(copy.lend("L1", T1)).isTrue();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.LENT);
        assertThat(copy.getLendingNumber()).isEqualTo("L1");
        assertThat(copy.lend("L1", T1)).as("redelivery of the same lending").isFalse();

        assertThat(copy.giveBack("L2")).as("another lending").isFalse();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.LENT);
        assertThat(copy.giveBack("L1")).isTrue();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.AVAILABLE);
        assertThat(copy.getLendingNumber()).isNull();
        assertThat(copy.giveBack("L1")).as("already returned").isFalse();
    }

    @Test
    void theLatestLendingWinsWhateverTheOrderOfArrival() {
        BookCopy copy = new BookCopy(ISBN, 1);
        copy.lend("L1", T1);
        assertThat(copy.lend("L2", T2)).as("the return of L1 is still on its way").isTrue();
        assertThat(copy.getLendingNumber()).isEqualTo("L2");
        assertThat(copy.getLentAt()).isEqualTo(T2);

        assertThat(copy.lend("L1", T1)).as("older").isFalse();
        assertThat(copy.lend("L3", T2)).as("not later").isFalse();
        assertThat(copy.lend("L3", null)).as("unknown start").isFalse();
        assertThat(copy.getLendingNumber()).isEqualTo("L2");
        assertThat(copy.giveBack("L2")).isTrue();
        assertThat(copy.getLentAt()).isNull();
    }

    @Test
    void aCopyLentByAPreviousVersionHasNoStartAndTheNextLendingWins() {
        BookCopy copy = new BookCopy(ISBN, 1);
        copy.lend("L1", null);
        assertThat(copy.lend("L2", T2)).isTrue();
        assertThat(copy.getLendingNumber()).isEqualTo("L2");
    }

    @Test
    void aLostCopyCannotBeLent() {
        BookCopy copy = new BookCopy(ISBN, 1);
        copy.markLost(SAGA, null);
        assertThatThrownBy(() -> copy.lend("L1", T1)).isInstanceOf(ConflictException.class);
        assertThat(copy.giveBack("L1")).isFalse();
    }

    @Test
    void markLostKeepsTheLendingAndIsIdempotentForTheSameSaga() {
        BookCopy copy = new BookCopy(ISBN, 1);
        copy.lend("L1", T1);
        assertThat(copy.markLost(SAGA, "L1")).isTrue();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.LOST);
        assertThat(copy.getLossSagaId()).isEqualTo(SAGA);
        assertThat(copy.getStatusBeforeLoss()).isEqualTo(BookCopyStatus.LENT);
        assertThat(copy.getLendingNumber()).isEqualTo("L1");
        assertThat(copy.markLost(SAGA, "L1")).isFalse();
    }

    @Test
    void markLostRecordsTheLendingOfAnAvailableCopy() {
        BookCopy copy = new BookCopy(ISBN, 1);
        assertThat(copy.markLost(SAGA, "L9")).isTrue();
        assertThat(copy.getLendingNumber()).isEqualTo("L9");
        assertThat(copy.getStatusBeforeLoss()).isEqualTo(BookCopyStatus.AVAILABLE);
    }

    @Test
    void markLostIsRefusedForAnotherSagaOrAnotherLending() {
        BookCopy lost = new BookCopy(ISBN, 1);
        lost.markLost(SAGA, null);
        assertThatThrownBy(() -> lost.markLost(OTHER_SAGA, null)).isInstanceOf(ConflictException.class)
                .hasMessage("COPY_ALREADY_LOST");

        BookCopy lent = new BookCopy(ISBN, 2);
        lent.lend("L1", T1);
        assertThatThrownBy(() -> lent.markLost(SAGA, "L2")).isInstanceOf(ConflictException.class)
                .hasMessage("COPY_LENT_IN_ANOTHER_LENDING");
        assertThat(lent.getStatus()).isEqualTo(BookCopyStatus.LENT);
        assertThat(lent.markLost(SAGA, null)).as("no lending in the request").isTrue();
        assertThatThrownBy(() -> new BookCopy(ISBN, 3).markLost(null, "L1")).isInstanceOf(NullPointerException.class);
    }

    @Test
    void onlyTheSagaThatLostTheCopyCanRevertIt() {
        BookCopy copy = new BookCopy(ISBN, 1);
        copy.lend("L1", T1);
        copy.markLost(SAGA, "L1");
        assertThat(copy.revertLoss(OTHER_SAGA)).isFalse();
        assertThat(copy.revertLoss(null)).isFalse();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.LOST);

        assertThat(copy.revertLoss(SAGA)).isTrue();
        assertThat(copy.getStatus()).isEqualTo(BookCopyStatus.LENT);
        assertThat(copy.getLossSagaId()).isNull();
        assertThat(copy.getStatusBeforeLoss()).isNull();
        assertThat(copy.revertLoss(SAGA)).as("already reverted").isFalse();
        assertThat(new BookCopy(ISBN, 2).revertLoss(SAGA)).as("never lost").isFalse();
    }
}
