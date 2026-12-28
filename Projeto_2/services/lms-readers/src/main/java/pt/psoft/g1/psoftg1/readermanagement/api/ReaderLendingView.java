package pt.psoft.g1.psoftg1.readermanagement.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLending;

import java.time.LocalDate;
import java.util.Map;

/** Same JSON as LendingView in P1. lostDate (RF3) only appears in a lost lending, as in lms-lendings. */
@Schema(description = "A Lending")
public record ReaderLendingView(String lendingNumber, String bookTitle, LocalDate startDate, LocalDate limitDate,
        LocalDate returnedDate, @JsonInclude(JsonInclude.Include.NON_NULL) LocalDate lostDate, Integer daysUntilReturn, Integer daysOverdue, Integer fineValueInCents,
        @JsonProperty("_links") Links links) {

    public record Links(Map<String, String> self, Map<String, String> book, Map<String, String> reader) {
    }

    public static ReaderLendingView of(ReaderLending lending, LocalDate today) {
        return new ReaderLendingView(lending.getLendingNumber(), lending.getBookTitle(), lending.getStartDate(),
                lending.getLimitDate(), lending.getReturnedDate(), lending.getLostDate(), lending.daysUntilReturn(today),
                lending.daysOverdue(today), lending.fineValueInCents(today),
                new Links(href("/api/lendings/", lending.getLendingNumber()),
                        href("/api/books/", lending.getIsbn()),
                        href("/api/readers/", lending.getReaderNumber())));
    }

    private static Map<String, String> href(String path, String id) {
        return Map.of("href", ServletUriComponentsBuilder.fromCurrentContextPath().path(path).path(id).toUriString());
    }
}
