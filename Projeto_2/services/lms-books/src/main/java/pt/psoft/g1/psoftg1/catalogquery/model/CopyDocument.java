package pt.psoft.g1.psoftg1.catalogquery.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(CopyDocument.COLLECTION)
public class CopyDocument {

    public static final String COLLECTION = "copy_views";

    @Id
    private String copyId;
    private String isbn;
    private String status;
    private String lendingNumber;
    private Long version;
    private Instant updatedAt;
}
