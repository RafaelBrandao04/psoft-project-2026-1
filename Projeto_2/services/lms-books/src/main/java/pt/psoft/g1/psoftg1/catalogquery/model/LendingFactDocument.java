package pt.psoft.g1.psoftg1.catalogquery.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * What the statistics need of one lending of lms-lendings: which book, when it started and when it was returned. One
 * document per lending instead of counters, because a counter cannot tell a redelivered event from a new lending. The
 * days are epoch days, so a duration is a subtraction inside the aggregation, with no time zones.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(LendingFactDocument.COLLECTION)
public class LendingFactDocument {

    public static final String COLLECTION = "lending_facts";

    @Id
    private String lendingNumber;
    private String isbn;
    private Long startDay;
    /** yyyy-MM of the start. */
    private String startMonth;
    /** Null while the copy is lent, and for ever when it was lost. */
    private Long returnedDay;
}
