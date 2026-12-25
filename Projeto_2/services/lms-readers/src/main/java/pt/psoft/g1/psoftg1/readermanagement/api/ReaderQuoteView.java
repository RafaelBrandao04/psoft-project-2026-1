package pt.psoft.g1.psoftg1.readermanagement.api;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReaderQuoteView extends ReaderView {
    private String quote;
}
