package pt.psoft.g1.psoftg1.shared.api;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequest<T> {
    @Valid
    private Page page = new Page();

    @Valid
    private T query;
}
