package pt.psoft.g1.psoftg1.readermanagement.repositories;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands out the {year}/{seq} numbers. The UPDATE locks the row of the year until the caller commits, so concurrent
 * registrations wait for each other, also across replicas, instead of computing the same number.
 */
@Component
@RequiredArgsConstructor
public class ReaderNumberAllocator {

    private static final String HIGHEST_IN_USE = "SELECT COALESCE(MAX(CAST(SUBSTRING(reader_number, 6) AS INTEGER)), 0) "
            + "FROM reader_details WHERE reader_number LIKE ?";

    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.MANDATORY)
    public int nextFor(int year) {
        if (increment(year) == 0) {
            Integer highest = jdbcTemplate.queryForObject(HIGHEST_IN_USE, Integer.class, year + "/%");
            jdbcTemplate.update("INSERT INTO reader_number_sequences (reader_year, last_number) VALUES (?, ?) "
                    + "ON CONFLICT DO NOTHING", year, highest);
            increment(year);
        }
        Integer number = jdbcTemplate.queryForObject(
                "SELECT last_number FROM reader_number_sequences WHERE reader_year = ?", Integer.class, year);
        if (number == null) {
            throw new IllegalStateException("No reader number sequence for year " + year);
        }
        return number;
    }

    private int increment(int year) {
        return jdbcTemplate.update(
                "UPDATE reader_number_sequences SET last_number = last_number + 1 WHERE reader_year = ?", year);
    }
}
