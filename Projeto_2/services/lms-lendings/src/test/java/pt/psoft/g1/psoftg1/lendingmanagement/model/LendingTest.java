package pt.psoft.g1.psoftg1.lendingmanagement.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.FINE;
import static pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings.TODAY;

class LendingTest {

    private static final LendingNumber NUMBER = new LendingNumber(2026, 7);

    private static Lending start(int period, int fine) {
        return Lending.start(NUMBER, "2026/1", "9782826012092", "COPY-9782826012092-01", "O Principezinho",
                "Infantil", TODAY, period, fine, "STANDARD");
    }

    @Nested
    class Start {

        @Test
        void keepsTheReferencesAndComputesTheLimitDate() {
            Lending lending = start(15, FINE);

            assertThat(lending.getLendingNumber()).isEqualTo("2026/7");
            assertThat(lending.getReaderNumber()).isEqualTo("2026/1");
            assertThat(lending.getIsbn()).isEqualTo("9782826012092");
            assertThat(lending.getCopyId()).isEqualTo("COPY-9782826012092-01");
            assertThat(lending.getBookTitle()).isEqualTo("O Principezinho");
            assertThat(lending.getGenre()).isEqualTo("Infantil");
            assertThat(lending.getStartDate()).isEqualTo(TODAY);
            assertThat(lending.getLimitDate()).isEqualTo(TODAY.plusDays(15));
            assertThat(lending.getFineValuePerDayInCents()).isEqualTo(FINE);
            assertThat(lending.getPolicyName()).isEqualTo("STANDARD");
            assertThat(lending.getRenewalCount()).isZero();
            assertThat(lending.getReturnedDate()).isNull();
            assertThat(lending.getOutcome()).isNull();
            assertThat(lending.isActive()).isTrue();
            assertThat(lending.isOverdueNotified()).isFalse();
        }

        @Test
        void acceptsTheSmallestPeriodAndAFreeLending() {
            Lending lending = start(1, 0);

            assertThat(lending.getLimitDate()).isEqualTo(TODAY.plusDays(1));
            assertThat(lending.getFineValuePerDayInCents()).isZero();
        }

        @Test
        void refusesAPeriodOfZeroDays() {
            assertThatThrownBy(() -> start(0, FINE)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void refusesANegativeFine() {
            assertThatThrownBy(() -> start(15, -1)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void refusesMissingNumberOrDate() {
            assertThatThrownBy(() -> Lending.start(null, "r", "i", "c", "t", "g", TODAY, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Lending.start(NUMBER, "r", "i", "c", "t", "g", null, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void refusesBlankReferences() {
            assertThatThrownBy(() -> Lending.start(NUMBER, " ", "i", "c", "t", "g", TODAY, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("readerNumber");
            assertThatThrownBy(() -> Lending.start(NUMBER, "r", null, "c", "t", "g", TODAY, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("isbn");
            assertThatThrownBy(() -> Lending.start(NUMBER, "r", "i", "", "t", "g", TODAY, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("copyId");
            assertThatThrownBy(() -> Lending.start(NUMBER, "r", "i", "c", null, "g", TODAY, 15, FINE, "STANDARD"))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("bookTitle");
            assertThatThrownBy(() -> Lending.start(NUMBER, "r", "i", "c", "t", "g", TODAY, 15, FINE, " "))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("policyName");
        }

        @Test
        void genreIsOptional() {
            Lending lending = Lending.start(NUMBER, "r", "i", "c", "t", null, TODAY, 15, FINE, "STANDARD");

            assertThat(lending.getGenre()).isNull();
        }
    }

    @Nested
    class DatesAndFines {

        private final Lending lending = start(15, FINE);
        private final LocalDate limit = TODAY.plusDays(15);

        @Test
        void onTheLimitDateItIsNotOverdue() {
            assertThat(lending.isOverdue(limit)).isFalse();
            assertThat(lending.getDaysDelayed(limit)).isZero();
            assertThat(lending.getDaysUntilReturn(limit)).contains(0);
            assertThat(lending.getDaysOverdue(limit)).isEmpty();
            assertThat(lending.getFineValueInCents(limit)).isEmpty();
        }

        @Test
        void theDayBeforeTheLimitOneDayRemains() {
            assertThat(lending.getDaysUntilReturn(limit.minusDays(1))).contains(1);
        }

        @Test
        void theDayAfterTheLimitItIsOneDayOverdue() {
            LocalDate dayAfter = limit.plusDays(1);

            assertThat(lending.isOverdue(dayAfter)).isTrue();
            assertThat(lending.getDaysDelayed(dayAfter)).isEqualTo(1);
            assertThat(lending.getDaysUntilReturn(dayAfter)).isEmpty();
            assertThat(lending.getDaysOverdue(dayAfter)).contains(1);
            assertThat(lending.getFineValueInCents(dayAfter)).contains(FINE);
        }

        @Test
        void theFineGrowsWithEveryDayOfDelay() {
            assertThat(lending.getFineValueInCents(limit.plusDays(3))).contains(3 * FINE);
        }

        @Test
        void aReturnedLendingCountsTheDelayUntilTheReturnDate() {
            lending.markReturned(0, null, limit.plusDays(2));
            LocalDate muchLater = limit.plusDays(30);

            assertThat(lending.isOverdue(muchLater)).isFalse();
            assertThat(lending.getDaysDelayed(muchLater)).isEqualTo(2);
            assertThat(lending.getDaysOverdue(muchLater)).contains(2);
            assertThat(lending.getFineValueInCents(muchLater)).contains(2 * FINE);
            assertThat(lending.getDaysUntilReturn(muchLater)).isEmpty();
        }
    }

    @Nested
    class Return {

        @Test
        void recordsTheReturnTheCommentaryAndTheDuration() {
            Lending lending = start(15, FINE);

            lending.markReturned(0, "Great book", TODAY.plusDays(10));

            assertThat(lending.isActive()).isFalse();
            assertThat(lending.getOutcome()).isEqualTo(LendingOutcome.RETURNED);
            assertThat(lending.getReturnedDate()).isEqualTo(TODAY.plusDays(10));
            assertThat(lending.getCommentary()).isEqualTo("Great book");
            assertThat(lending.getDurationInDays()).isEqualTo(10);
        }

        @Test
        void withoutCommentaryKeepsNone() {
            Lending lending = start(15, FINE);

            lending.markReturned(0, null, TODAY);

            assertThat(lending.getCommentary()).isNull();
            assertThat(lending.getDurationInDays()).isZero();
        }

        @Test
        void onTheLimitDateIsOnTimeAndOneDayLaterIsNot() {
            assertThat(TestLendings.returned(TODAY, 15, 0).wasReturnedOnTime()).isTrue();
            assertThat(TestLendings.returned(TODAY, 15, 1).wasReturnedOnTime()).isFalse();
        }

        @Test
        void anActiveLendingWasNotReturnedOnTime() {
            assertThat(start(15, FINE).wasReturnedOnTime()).isFalse();
        }

        @Test
        void cannotReturnTwice() {
            Lending lending = start(15, FINE);
            lending.markReturned(0, null, TODAY);

            assertThatThrownBy(() -> lending.markReturned(0, null, TODAY))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void aStaleVersionIsAConflict() {
            Lending lending = start(15, FINE);

            assertThatThrownBy(() -> lending.markReturned(1, null, TODAY)).isInstanceOf(ConflictException.class);
            assertThat(lending.isActive()).isTrue();
        }
    }

    @Nested
    class Renew {

        @Test
        void extendsTheLimitDateAndCountsTheRenewal() {
            Lending lending = start(15, FINE);

            lending.renew(7, 0, TODAY);

            assertThat(lending.getLimitDate()).isEqualTo(TODAY.plusDays(22));
            assertThat(lending.getRenewalCount()).isEqualTo(1);
        }

        @Test
        void onTheLimitDateItCanStillBeRenewed() {
            Lending lending = start(15, FINE);

            lending.renew(1, 0, TODAY.plusDays(15));

            assertThat(lending.getLimitDate()).isEqualTo(TODAY.plusDays(16));
        }

        @Test
        void anOverdueLendingCannotBeRenewed() {
            Lending lending = start(15, FINE);

            assertThatThrownBy(() -> lending.renew(7, 0, TODAY.plusDays(16)))
                    .isInstanceOf(LendingForbiddenException.class);
        }

        @Test
        void anEndedLendingCannotBeRenewed() {
            Lending lending = start(15, FINE);
            lending.markReturned(0, null, TODAY);

            assertThatThrownBy(() -> lending.renew(7, 0, TODAY)).isInstanceOf(LendingForbiddenException.class);
        }

        @Test
        void theRenewalPeriodMustBePositive() {
            Lending lending = start(15, FINE);

            assertThatThrownBy(() -> lending.renew(0, 0, TODAY)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void aStaleVersionIsAConflict() {
            Lending lending = start(15, FINE);

            assertThatThrownBy(() -> lending.renew(7, 3, TODAY)).isInstanceOf(ConflictException.class);
            assertThat(lending.getRenewalCount()).isZero();
        }
    }

    @Test
    void theOverdueNotificationIsRemembered() {
        Lending lending = start(15, FINE);

        lending.markOverdueNotified();

        assertThat(lending.isOverdueNotified()).isTrue();
    }

    @Test
    void daysUntilReturnOfAnEndedLendingIsEmpty() {
        Lending lending = start(15, FINE);
        lending.markReturned(0, null, TODAY);

        assertThat(lending.getDaysUntilReturn(TODAY)).isEqualTo(Optional.empty());
    }
}
