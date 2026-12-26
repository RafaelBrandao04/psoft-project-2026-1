package pt.psoft.g1.psoftg1.shared.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Full state of an author after a change (AuthorCreated / AuthorUpdated). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthorEventPayload(Long authorNumber, String name, String bio, String photo, Long version) {
}
