package pt.psoft.g1.psoftg1.catalogquery.model;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/**
 * Indexes for every read path of {@code CatalogQueryService} (prefix searches by title, genre and author name, books
 * of an author, copies of a book) and of the statistics. Created at start-up and idempotent, so every replica can run it.
 */
@Component
@RequiredArgsConstructor
public class ReadModelIndexes {

    private static final Logger log = LoggerFactory.getLogger(ReadModelIndexes.class);

    private final MongoTemplate mongo;

    @EventListener(ApplicationReadyEvent.class)
    public void ensureIndexes() {
        try {
            createIndexes();
        } catch (DataAccessException ex) {
            // The replica still starts (its health shows MongoDB down); the indexes are created by the next start.
            log.warn("[BOOKS-QUERY] Could not create the read model indexes: {}", ex.getMessage());
        }
    }

    private void createIndexes() {
        var books = mongo.indexOps(BookDocument.class);
        books.ensureIndex(new Index("title", Sort.Direction.ASC));
        books.ensureIndex(new Index("genre", Sort.Direction.ASC));
        books.ensureIndex(new Index("authors.authorNumber", Sort.Direction.ASC));
        books.ensureIndex(new Index("authors.name", Sort.Direction.ASC));
        mongo.indexOps(AuthorDocument.class).ensureIndex(new Index("name", Sort.Direction.ASC));
        mongo.indexOps(CopyDocument.class).ensureIndex(new Index("isbn", Sort.Direction.ASC));
        mongo.indexOps(LendingFactDocument.class).ensureIndex(new Index("startDay", Sort.Direction.ASC));
        mongo.indexOps(LendingFactDocument.class).ensureIndex(new Index("isbn", Sort.Direction.ASC));
        mongo.indexOps(ReaderInterestsDocument.class).ensureIndex(new Index("username", Sort.Direction.ASC));
    }
}
