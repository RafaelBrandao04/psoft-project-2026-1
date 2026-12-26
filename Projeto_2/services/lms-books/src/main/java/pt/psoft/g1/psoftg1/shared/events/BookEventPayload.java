package pt.psoft.g1.psoftg1.shared.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Full state of a book after a change (BOOK_CREATED / BOOK_UPDATED). A superset of the supplied BookViewAMQP
 * ({@code isbn, title, description, genre, authorIds, version}), so its consumers keep working (Tolerant Reader).
 * {@code version} is the aggregate version: the read model only applies an event newer than what it holds.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookEventPayload(
        String isbn,
        String title,
        String description,
        String genre,
        List<Long> authorIds,
        List<AuthorRef> authors,
        String photo,
        Long version) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuthorRef(Long authorNumber, String name) {
    }
}
