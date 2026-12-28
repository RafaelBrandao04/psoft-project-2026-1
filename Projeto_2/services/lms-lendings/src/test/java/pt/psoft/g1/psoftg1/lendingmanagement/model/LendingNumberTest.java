package pt.psoft.g1.psoftg1.lendingmanagement.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LendingNumberTest {

    @Test
    void formatsAsYearSlashSequential() {
        assertThat(new LendingNumber(2026, 15)).hasToString("2026/15");
    }

    @Test
    void parsesItsOwnFormat() {
        assertThat(LendingNumber.parse("2026/15")).isEqualTo(new LendingNumber(2026, 15));
        assertThat(LendingNumber.parse("2026/1")).isEqualTo(new LendingNumber(2026, 1));
    }

    @Test
    void acceptsTheYearBoundaries() {
        assertThat(new LendingNumber(1970, 1).year()).isEqualTo(1970);
        assertThat(new LendingNumber(9999, 1).year()).isEqualTo(9999);
    }

    @Test
    void refusesYearsOutOfRange() {
        assertThatThrownBy(() -> new LendingNumber(1969, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingNumber(10000, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesASequentialBelowOne() {
        assertThatThrownBy(() -> new LendingNumber(2026, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2026", "2026/", "26/15", "20261/5", "abcd/1", "2026/x", "2026-15"})
    void refusesMalformedText(String value) {
        assertThatThrownBy(() -> LendingNumber.parse(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesNull() {
        assertThatThrownBy(() -> LendingNumber.parse(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theSequenceHandsOutConsecutiveNumbers() {
        LendingNumberSequence sequence = new LendingNumberSequence(2026);

        assertThat(sequence.next()).isEqualTo(new LendingNumber(2026, 1));
        assertThat(sequence.next()).isEqualTo(new LendingNumber(2026, 2));
        assertThat(sequence.getLastValue()).isEqualTo(2);
        assertThat(sequence.getYear()).isEqualTo(2026);
    }

    @Test
    void theSequenceStartsAfterTheOffset() {
        LendingNumberSequence sequence = new LendingNumberSequence(2026, 500);

        assertThat(sequence.next()).isEqualTo(new LendingNumber(2026, 501));
    }

    @Test
    void theSequenceRefusesANegativeOffsetOrAnInvalidYear() {
        assertThatThrownBy(() -> new LendingNumberSequence(2026, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingNumberSequence(1969, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new LendingNumberSequence(1970, 0).getYear()).isEqualTo(1970);
    }
}
