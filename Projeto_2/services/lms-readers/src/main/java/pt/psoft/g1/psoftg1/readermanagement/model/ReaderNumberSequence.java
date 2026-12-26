package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/** Last reader number handed out in each year. Written only by ReaderNumberAllocator. */
@Entity
@Table(name = "reader_number_sequences")
@Getter
public class ReaderNumberSequence {

    @Id
    @Column(name = "reader_year", nullable = false, updatable = false)
    private Integer readerYear;

    @Column(name = "last_number", nullable = false)
    private int lastNumber;

    protected ReaderNumberSequence() {
        // for ORM only
    }
}
