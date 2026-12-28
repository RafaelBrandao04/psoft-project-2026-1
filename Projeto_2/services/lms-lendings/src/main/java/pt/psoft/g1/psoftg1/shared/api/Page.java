package pt.psoft.g1.psoftg1.shared.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;

/** Paging of the P1 API (page number from 1, at most 100 records). */
@Data
@AllArgsConstructor
public class Page {

    @Min(value = 1, message = "Paging must start with page 1")
    private int number;

    @Min(value = 1, message = "You can request minimum 1 records")
    @Max(value = 100, message = "You can request maximum 100 records")
    private int limit;

    public Page() {
        this(1, 10);
    }

    public org.springframework.data.domain.Pageable toPageable() {
        return org.springframework.data.domain.PageRequest.of(number - 1, limit);
    }
}
