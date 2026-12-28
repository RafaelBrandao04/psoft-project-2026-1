package pt.psoft.g1.psoftg1.lendingmanagement.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;

class BookCopyLossTest {

    private static final UUID SAGA = UUID.fromString("9999cccc-8888-4777-8666-555544443333");
    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final Lending lending = TestLendings.activeOnTime();
    private final BookCopyLoss loss = BookCopyLoss.report(SAGA, lending, TODAY, NOW, TIMEOUT);

    @Test
    void startsPendingWithTheKeysOfTheLending() {
        assertThat(loss.getSagaId()).isEqualTo(SAGA);
        assertThat(loss.getLendingNumber()).isEqualTo(lending.getLendingNumber());
        assertThat(loss.getReaderNumber()).isEqualTo(lending.getReaderNumber());
        assertThat(loss.getIsbn()).isEqualTo(lending.getIsbn());
        assertThat(loss.getCopyId()).isEqualTo(lending.getCopyId());
        assertThat(loss.getReportedDate()).isEqualTo(TODAY);
        assertThat(loss.getRequestedAt()).isEqualTo(NOW);
        assertThat(loss.getDeadline()).isEqualTo(NOW.plusSeconds(60));
        assertThat(loss.getStatus()).isEqualTo(BookCopyLossStatus.PENDING);
        assertThat(loss.isPending()).isTrue();
        assertThat(loss.isUndone()).isFalse();
        assertThat(loss.isCopyMarkedLost()).isFalse();
        assertThat(loss.isReaderBlocked()).isFalse();
        assertThat(loss.getFinishedAt()).isNull();
    }

    @Test
    void refusesMissingData() {
        assertThatThrownBy(() -> BookCopyLoss.report(null, lending, TODAY, NOW, TIMEOUT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BookCopyLoss.report(SAGA, null, TODAY, NOW, TIMEOUT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BookCopyLoss.report(SAGA, lending, null, NOW, TIMEOUT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BookCopyLoss.report(SAGA, lending, TODAY, null, TIMEOUT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BookCopyLoss.report(SAGA, lending, TODAY, NOW, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> loss.confirmReaderBlocked(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> loss.cancel("x", null)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void refusesATimeoutThatIsNotPositive(long seconds) {
        assertThatThrownBy(() -> BookCopyLoss.report(SAGA, lending, TODAY, NOW, Duration.ofSeconds(seconds)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void completesOnlyAfterBothConfirmationsInAnyOrder(boolean copyFirst) {
        if (copyFirst) {
            loss.confirmCopyMarkedLost();
        } else {
            loss.confirmReaderBlocked(NOW);
        }
        assertThat(loss.isConfirmedByAll()).isFalse();
        assertThatThrownBy(() -> loss.complete(NOW)).isInstanceOf(IllegalStateException.class);

        if (copyFirst) {
            loss.confirmReaderBlocked(NOW);
        } else {
            loss.confirmCopyMarkedLost();
        }
        assertThat(loss.isConfirmedByAll()).isTrue();
        loss.complete(NOW.plusSeconds(2));

        assertThat(loss.getStatus()).isEqualTo(BookCopyLossStatus.COMPLETED);
        assertThat(loss.getFinishedAt()).isEqualTo(NOW.plusSeconds(2));
        assertThat(loss.getReaderBlockedAt()).isEqualTo(NOW);
        assertThat(loss.getFailureReason()).isNull();
        assertThat(loss.isPending()).isFalse();
        assertThat(loss.isUndone()).isFalse();
    }

    @Test
    void aFailedOrCancelledLossIsUndoneAndFinal() {
        loss.fail("lms-books: COPY_NOT_FOUND", NOW);
        assertThat(loss.getStatus()).isEqualTo(BookCopyLossStatus.FAILED);
        assertThat(loss.getFailureReason()).isEqualTo("lms-books: COPY_NOT_FOUND");
        assertThat(loss.isUndone()).isTrue();

        assertThatThrownBy(loss::confirmCopyMarkedLost).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> loss.confirmReaderBlocked(NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> loss.complete(NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> loss.fail("again", NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> loss.cancel("again", NOW)).isInstanceOf(IllegalStateException.class);

        BookCopyLoss other = BookCopyLoss.report(SAGA, lending, TODAY, NOW, TIMEOUT);
        other.cancel("SAGA_TIMEOUT", NOW);
        assertThat(other.getStatus()).isEqualTo(BookCopyLossStatus.CANCELLED);
        assertThat(other.isUndone()).isTrue();
    }

    @Test
    void cutsAReasonThatDoesNotFitTheColumn() {
        String longest = "x".repeat(500);
        loss.fail(longest + "y", NOW);
        assertThat(loss.getFailureReason()).isEqualTo(longest);

        BookCopyLoss exact = BookCopyLoss.report(SAGA, lending, TODAY, NOW, TIMEOUT);
        exact.fail(longest, NOW);
        assertThat(exact.getFailureReason()).isEqualTo(longest);
    }
}
