package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.CopyDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.FeatureReleaseDocument;
import pt.psoft.g1.psoftg1.shared.events.AuthorEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookEventPayload;
import pt.psoft.g1.psoftg1.shared.events.BookCopyEventPayload;
import pt.psoft.g1.psoftg1.shared.events.FeatureReleaseEventPayload;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;

/**
 * Applies the catalogue events to the read model. Every event carries the full state and the aggregate version, and a
 * document is only written when the event is newer than what it holds (conditional upsert). That makes the projection
 * idempotent and tolerant to redeliveries and to events out of order, which happen because all query replicas consume
 * the same queue. No processed_events table is needed.
 */
@Component
@RequiredArgsConstructor
public class CatalogProjection {

    private final MongoTemplate mongo;

    /** Returns false when the event was not newer than the stored document (duplicate or out of order). */
    public boolean applyBook(BookEventPayload event) {
        requireKeyAndVersion(event.isbn(), event.version(), "book");
        Update update = new Update()
                .set("title", event.title())
                .set("description", event.description())
                .set("genre", event.genre())
                .set("authors", resolveAuthors(event))
                .set("photo", event.photo())
                .set("version", event.version())
                .set("updatedAt", Instant.now());
        return upsertIfNewer(event.isbn(), event.version(), update, BookDocument.class);
    }

    /** Applies an author change and, when it is newer, renames the author inside the books where it appears. */
    public boolean applyAuthor(AuthorEventPayload event) {
        requireKeyAndVersion(event.authorNumber(), event.version(), "author");
        Update update = new Update()
                .set("name", event.name())
                .set("bio", event.bio())
                .set("photo", event.photo())
                .set("version", event.version())
                .set("updatedAt", Instant.now());
        boolean applied = upsertIfNewer(event.authorNumber(), event.version(), update, AuthorDocument.class);
        if (applied) {
            mongo.updateMulti(Query.query(where("authors.authorNumber").is(event.authorNumber())),
                    new Update().set("authors.$[a].name", event.name())
                            .filterArray(where("a.authorNumber").is(event.authorNumber())),
                    BookDocument.class);
        }
        return applied;
    }

    /** Copy events without a state (a refused RF3 step) change nothing in the read model. */
    public boolean applyCopy(BookCopyEventPayload event) {
        if (event.status() == null || event.version() == null) {
            return false;
        }
        requireKeyAndVersion(event.copyId(), event.version(), "copy");
        Update update = new Update()
                .set("isbn", event.isbn())
                .set("status", event.status())
                .set("lendingNumber", event.lendingNumber())
                .set("version", event.version())
                .set("updatedAt", Instant.now());
        return upsertIfNewer(event.copyId(), event.version(), update, CopyDocument.class);
    }

    /** The release of a feature (ISSUE-22 / #51): the newest change wins, like every other document here. */
    public boolean applyFeatureRelease(FeatureReleaseEventPayload event) {
        requireKeyAndVersion(event.feature(), event.version(), "feature release");
        Update update = new Update()
                .set("stage", event.stage())
                .set("internalUsers", event.internalUsers() != null ? event.internalUsers() : List.of())
                .set("betaUsers", event.betaUsers() != null ? event.betaUsers() : List.of())
                .set("changedBy", event.changedBy())
                .set("changedAt", event.changedAt())
                .set("reason", event.reason())
                .set("version", event.version())
                .set("updatedAt", Instant.now());
        return upsertIfNewer(event.feature(), event.version(), update, FeatureReleaseDocument.class);
    }

    /**
     * The names come from the author documents when known: an author renamed after the book event was built must not
     * be overwritten by the older name carried by that event.
     */
    private List<BookDocument.AuthorRef> resolveAuthors(BookEventPayload event) {
        List<BookEventPayload.AuthorRef> refs = event.authors() != null ? event.authors()
                : event.authorIds() != null
                        ? event.authorIds().stream().map(n -> new BookEventPayload.AuthorRef(n, null)).toList()
                        : List.of();
        List<Long> numbers = refs.stream().map(BookEventPayload.AuthorRef::authorNumber).toList();
        Map<Long, AuthorDocument> known = numbers.isEmpty() ? Map.of()
                : mongo.find(Query.query(where("_id").in(numbers)), AuthorDocument.class).stream()
                        .collect(Collectors.toMap(AuthorDocument::getAuthorNumber, Function.identity()));
        return refs.stream()
                .map(ref -> new BookDocument.AuthorRef(ref.authorNumber(),
                        known.containsKey(ref.authorNumber()) ? known.get(ref.authorNumber()).getName() : ref.name()))
                .toList();
    }

    private boolean upsertIfNewer(Object id, long version, Update update, Class<?> type) {
        Query newerThanStored = Query.query(where("_id").is(id)
                .orOperator(where("version").lt(version), where("version").exists(false)));
        try {
            UpdateResult result = mongo.upsert(newerThanStored, update, type);
            return result.getModifiedCount() > 0 || result.getUpsertedId() != null;
        } catch (DuplicateKeyException notNewer) {
            // The document exists with this version or a newer one: the query did not match and the upsert tried to
            // insert the same _id. The event is stale.
            return false;
        }
    }

    private static void requireKeyAndVersion(Object key, Long version, String what) {
        if (key == null || version == null) {
            throw new IllegalArgumentException("A " + what + " event needs its key and version");
        }
    }
}
