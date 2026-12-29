package pt.psoft.g1.psoftg1.catalogquery.projection;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.catalogquery.model.LendingFactDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelMarker;
import pt.psoft.g1.psoftg1.catalogquery.model.ReaderInterestsDocument;
import pt.psoft.g1.psoftg1.shared.release.Cohort;

/**
 * Keeps what the statistics and the suggestions need of lms-lendings and lms-readers (TM-01, point 7).
 * <p>
 * The start and the return of a lending never change and each event only writes its own fields, so events can be
 * repeated or arrive in any order. Interests do change: like the catalogue, the newest version wins.
 */
@Component
@RequiredArgsConstructor
public class LibraryActivityProjection {

    private final MongoTemplate mongo;

    public void lendingStarted(String lendingNumber, String isbn, String startDate) {
        upsertLending(lendingNumber, isbn, parse(startDate, "startDate"), null);
    }

    public void lendingReturned(String lendingNumber, String isbn, String returnedDate) {
        upsertLending(lendingNumber, isbn, null, parse(returnedDate, "returnedDate"));
    }

    /** One page of the lendings that lms-lendings already had. The last page ends the requests for the history. */
    public void lendingHistory(JsonNode payload) {
        for (JsonNode lending : payload.path("lendings")) {
            String returned = lending.path("returnedDate").asText(null);
            upsertLending(lending.path("lendingNumber").asText(null), lending.path("isbn").asText(null),
                    parse(lending.path("startDate").asText(null), "startDate"),
                    returned == null ? null : parse(returned, "returnedDate"));
        }
        if (payload.path("last").asBoolean(false)) {
            mongo.save(new ReadModelMarker(ReadModelMarker.LENDING_HISTORY, Instant.now()));
        }
    }

    /** Returns false when the event is not newer, or comes from a version of lms-readers that sends no interests. */
    public boolean readerInterests(JsonNode payload) {
        JsonNode version = payload.path("version");
        if (!payload.path("interests").isArray() || !version.canConvertToLong()) {
            return false;
        }
        String readerNumber = required(payload.path("readerNumber").asText(null), "readerNumber");
        List<String> interests = new ArrayList<>();
        payload.path("interests").forEach(interest -> interests.add(interest.asText()));
        Update update = new Update()
                .set("username", Cohort.normalise(required(payload.path("username").asText(null), "username")))
                .set("interests", interests)
                .set("version", version.asLong());
        try {
            UpdateResult result = mongo.upsert(Query.query(where("_id").is(readerNumber)
                    .and("version").lt(version.asLong())), update, ReaderInterestsDocument.class);
            return result.getModifiedCount() > 0 || result.getUpsertedId() != null;
        } catch (DuplicateKeyException notNewer) {
            return false;
        }
    }

    /** RF1 ended: lms-readers moved the interests in the Saga, without one event per reader. */
    public boolean genreConsolidated(String sourceGenre, String targetGenre) {
        required(sourceGenre, "sourceGenre");
        required(targetGenre, "targetGenre");
        Pattern source = Pattern.compile("^" + Pattern.quote(sourceGenre) + "$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        List<ReaderInterestsDocument> affected = mongo.find(
                Query.query(where("interests").regex(source.pattern(), "i")), ReaderInterestsDocument.class);
        for (ReaderInterestsDocument reader : affected) {
            Set<String> interests = new LinkedHashSet<>();
            reader.getInterests().forEach(i -> interests.add(source.matcher(i).matches() ? targetGenre : i));
            // only over the interests just read: a newer reader event may have replaced them meanwhile
            mongo.updateFirst(Query.query(where("_id").is(reader.getReaderNumber())
                    .and("version").is(reader.getVersion())),
                    new Update().set("interests", new ArrayList<>(interests)), ReaderInterestsDocument.class);
        }
        return !affected.isEmpty();
    }

    private void upsertLending(String lendingNumber, String isbn, LocalDate start, LocalDate returned) {
        required(lendingNumber, "lendingNumber");
        Update update = new Update().set("isbn", required(isbn, "isbn"));
        if (start != null) {
            update.set("startDay", start.toEpochDay()).set("startMonth", start.toString().substring(0, 7));
        }
        if (returned != null) {
            update.set("returnedDay", returned.toEpochDay());
        }
        mongo.upsert(Query.query(where("_id").is(lendingNumber)), update, LendingFactDocument.class);
    }

    private static LocalDate parse(String date, String field) {
        try {
            return LocalDate.parse(required(date, field));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(field + " is not a date: " + date, ex);
        }
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
