package pt.psoft.g1.psoftg1.lendingmanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Last sequential used in each year. Read with a pessimistic lock, so several replicas of lms-lendings never hand out
 * the same lending number (the replicas share this service's database).
 */
@Entity
@Table(name = "lending_number_sequences")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LendingNumberSequence {

    @Id
    @Column(name = "lending_year")
    private int year;

    @Column(name = "last_value", nullable = false)
    private int lastValue;

    public LendingNumberSequence(int year) {
        this(year, 0);
    }

    /**
     * @param firstSequentialOffset sequentials already used for this year elsewhere: while the monolith still holds
     *                              the historical lendings (Strangler Fig), the numbers handed out here start after it.
     */
    public LendingNumberSequence(int year, int firstSequentialOffset) {
        if (year < 1970) {
            throw new IllegalArgumentException("Invalid year " + year);
        }
        if (firstSequentialOffset < 0) {
            throw new IllegalArgumentException("The sequential offset cannot be negative");
        }
        this.year = year;
        this.lastValue = firstSequentialOffset;
    }

    public LendingNumber next() {
        lastValue++;
        return new LendingNumber(year, lastValue);
    }
}
