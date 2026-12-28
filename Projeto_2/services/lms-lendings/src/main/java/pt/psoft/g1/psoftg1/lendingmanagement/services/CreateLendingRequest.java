package pt.psoft.g1.psoftg1.lendingmanagement.services;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Same body as the P1 monolith (isbn, readerNumber); copyId is optional and new. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "A DTO for creating a Lending")
public class CreateLendingRequest {

    @NotBlank
    @Size(min = 10, max = 13)
    private String isbn;

    @NotBlank
    @Size(min = 6, max = 16)
    private String readerNumber;

    @Schema(description = "Optional: the copy handed to the reader. When omitted, the first available copy is used.")
    @Size(max = 64)
    private String copyId;

    public CreateLendingRequest(String isbn, String readerNumber) {
        this(isbn, readerNumber, null);
    }
}
