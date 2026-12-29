package pt.psoft.g1.psoftg1.catalogquery.model;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** The genres a reader of lms-readers is interested in, for the suggestions. Found by the username of the JWT. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(ReaderInterestsDocument.COLLECTION)
public class ReaderInterestsDocument {

    public static final String COLLECTION = "reader_interests";

    @Id
    private String readerNumber;
    private String username;
    private List<String> interests = new ArrayList<>();
    /** Version of the reader in lms-readers. */
    private Long version;
}
