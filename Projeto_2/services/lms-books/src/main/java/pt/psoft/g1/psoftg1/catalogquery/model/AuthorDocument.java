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
@Document(AuthorDocument.COLLECTION)
public class AuthorDocument {

    public static final String COLLECTION = "author_views";

    @Id
    private Long authorNumber;
    private String name;
    private String bio;
    private String photo;
    private Long version;
    private Instant updatedAt;
}
