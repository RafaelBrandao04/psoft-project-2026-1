package pt.psoft.g1.psoftg1.shared.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequest<T> {
    @Valid
    @NotNull
    private Page page;

    @Valid
    @NotNull
    private T query;
}
