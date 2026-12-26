package pt.psoft.g1.psoftg1.catalogquery.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One document per book, already in the shape of the answers: authors and genre embedded, so a read is one lookup by
 * key with no joins (TM-01, B3). {@code version} is the version of the book in the command side.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(BookDocument.COLLECTION)
public class BookDocument {

    public static final String COLLECTION = "book_views";

    @Id
    private String isbn;
    private String title;
    private String description;
    private String genre;
    private List<AuthorRef> authors = new ArrayList<>();
    private String photo;
    private Long version;
    private Instant updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthorRef {
        private Long authorNumber;
        private String name;
    }
}
