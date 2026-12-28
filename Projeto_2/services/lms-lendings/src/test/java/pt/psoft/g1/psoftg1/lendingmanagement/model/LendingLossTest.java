package pt.psoft.g1.psoftg1.lendingmanagement.model;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.FINE;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;

/** RF3 rules of a lending: loss reported, confirmed or undone. */
class LendingLossTest {

    private static final UUID SAGA = UUID.randomUUID();
    private static final UUID OTHER_SAGA = UUID.randomUUID();

    @Test
    void aReportedLossKeepsTheLendingActiveButFrozen() {
        Lending lending = TestLendings.activeOnTime();
        assertThat(lending.isLossPending()).isFalse();

        lending.reportLoss(SAGA);

        assertThat(lending.isActive()).isTrue();
        assertThat(lending.isLossPending()).isTrue();
        assertThat(lending.getLostDate()).isNull();
        assertThatThrownBy(() -> lending.markReturned(0, null, TODAY)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> lending.renew(15, 0, TODAY)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> lending.reportLoss(OTHER_SAGA)).isInstanceOf(ConflictException.class);
        assertThat(lending.getLossSagaId()).isEqualTo(SAGA);
    }

    @Test
    void onlyAnActiveLendingCanBeReported() {
        Lending returned = TestLendings.returned(TODAY.minusDays(15), 15, 0);

        assertThatThrownBy(() -> returned.reportLoss(SAGA)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> TestLendings.activeOnTime().reportLoss(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aConfirmedLossClosesTheLendingAndKeepsTheHistory() {
        Lending lending = TestLendings.activeOnTime();
        lending.reportLoss(SAGA);

        lending.closeAsLost(SAGA, TODAY);

        assertThat(lending.getOutcome()).isEqualTo(LendingOutcome.LOST);
        assertThat(lending.isActive()).isFalse();
        assertThat(lending.isLossPending()).isFalse();
        assertThat(lending.getLostDate()).isEqualTo(TODAY);
        assertThat(lending.getLossSagaId()).isEqualTo(SAGA);
        assertThat(lending.getReturnedDate()).isNull();
        assertThat(lending.getReaderNumber()).isEqualTo("2026/1");
        assertThat(lending.getIsbn()).isEqualTo("9782826012092");
        assertThat(lending.getCopyId()).isEqualTo("COPY-9782826012092-01");
        assertThat(lending.wasReturnedOnTime()).isFalse();
        assertThat(lending.releaseLoss(SAGA)).isFalse();
        assertThatThrownBy(() -> lending.reportLoss(OTHER_SAGA)).isInstanceOf(ConflictException.class);
    }

    @Test
    void theFineStopsOnTheDayOfTheLoss() {
        Lending lending = TestLendings.activeOverdue(3);
        lending.reportLoss(SAGA);
        lending.closeAsLost(SAGA, TODAY);

        assertThat(lending.getDaysDelayed(TODAY.plusDays(30))).isEqualTo(3);
        assertThat(lending.getFineValueInCents(TODAY.plusDays(30))).contains(3 * FINE);
        assertThat(lending.isOverdue(TODAY.plusDays(30))).isFalse();
    }

    @Test
    void onlyTheSagaThatReportedTheLossClosesTheLending() {
        Lending lending = TestLendings.activeOnTime();
        assertThatThrownBy(() -> lending.closeAsLost(SAGA, TODAY)).isInstanceOf(IllegalStateException.class);

        lending.reportLoss(SAGA);

        assertThatThrownBy(() -> lending.closeAsLost(OTHER_SAGA, TODAY)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> lending.closeAsLost(SAGA, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(lending.isActive()).isTrue();
    }

    @Test
    void anUndoneLossLetsTheLendingGoOn() {
        Lending lending = TestLendings.activeOnTime();
        assertThat(lending.releaseLoss(SAGA)).isFalse();
        lending.reportLoss(SAGA);

        assertThat(lending.releaseLoss(OTHER_SAGA)).isFalse();
        assertThat(lending.isLossPending()).isTrue();
        assertThat(lending.releaseLoss(SAGA)).isTrue();

        assertThat(lending.isLossPending()).isFalse();
        assertThat(lending.getLossSagaId()).isNull();
        lending.markReturned(0, null, TODAY);
        assertThat(lending.getOutcome()).isEqualTo(LendingOutcome.RETURNED);
    }
}
