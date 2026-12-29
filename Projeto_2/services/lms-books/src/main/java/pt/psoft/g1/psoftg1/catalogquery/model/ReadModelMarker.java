package pt.psoft.g1.psoftg1.catalogquery.model;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Remembers what the read model already received. An empty collection of lendings may be right (no lendings yet), so
 * it cannot say by itself whether the history still has to be asked for. It is lost together with the data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("read_model_markers")
public class ReadModelMarker {

    public static final String LENDING_HISTORY = "lending-history";

    @Id
    private String name;
    private Instant completedAt;
}
