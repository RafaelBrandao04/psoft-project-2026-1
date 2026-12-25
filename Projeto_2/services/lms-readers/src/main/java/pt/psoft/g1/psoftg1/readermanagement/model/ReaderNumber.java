package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.time.LocalDate;

@Embeddable
public class ReaderNumber implements Serializable {
    private static final long serialVersionUID = 1L;

    @Column(name = "READER_NUMBER", nullable = false, unique = true)
    private String readerNumber;

    public ReaderNumber(int year, int number) {
        if (number < 1) {
            throw new IllegalArgumentException("Reader sequence number must be positive");
        }
        this.readerNumber = year + "/" + number;
    }

    public ReaderNumber(int number) {
        this(LocalDate.now().getYear(), number);
    }

    protected ReaderNumber() {
    }

    @Override
    public String toString() {
        return this.readerNumber;
    }
}
