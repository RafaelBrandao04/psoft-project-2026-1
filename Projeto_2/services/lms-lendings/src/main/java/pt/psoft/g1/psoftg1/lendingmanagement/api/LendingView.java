package pt.psoft.g1.psoftg1.lendingmanagement.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

/** Same representation as the P1 monolith (ASR-COMPAT): fields, names and HAL-like _links. */
@Data
@Schema(description = "A Lending")
public class LendingView {

    private String lendingNumber;
    private String bookTitle;
    private LocalDate startDate;
    private LocalDate limitDate;
    private LocalDate returnedDate;

    /** RF3, new in P2: present only in lendings closed with a lost copy, so the other ones stay as in P1. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private LocalDate lostDate;
    private Integer daysUntilReturn;
    private Integer daysOverdue;
    private Integer fineValueInCents;

    @JsonProperty("_links")
    private Links links;

    @Data
    public static class Links {
        private Map<String, String> self;
        private Map<String, String> book;
        private Map<String, String> reader;
    }
}
