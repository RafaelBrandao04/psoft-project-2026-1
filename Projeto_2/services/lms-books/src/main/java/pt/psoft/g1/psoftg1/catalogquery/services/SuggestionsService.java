package pt.psoft.g1.psoftg1.catalogquery.services;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReaderInterestsDocument;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;

/**
 * Books of the genres a reader is interested in, up to {@code suggestionsLimitPerGenre} of each (P1). The interests
 * are a local copy, so the suggestions keep working while lms-readers is down.
 */
@Service
public class SuggestionsService {

    private final MongoTemplate mongo;
    private final int limitPerGenre;

    public SuggestionsService(MongoTemplate mongo, @Value("${suggestionsLimitPerGenre:2}") int limitPerGenre) {
        this.mongo = mongo;
        this.limitPerGenre = limitPerGenre;
    }

    public List<BookDocument> suggestionsFor(String username) {
        ReaderInterestsDocument reader = username == null ? null
                : mongo.findOne(Query.query(where("username").is(username)), ReaderInterestsDocument.class);
        if (reader == null) {
            throw new NotFoundException("Reader not found with provided login");
        }
        if (reader.getInterests().isEmpty()) {
            throw new NotFoundException("Reader has no interests");
        }
        Map<String, BookDocument> books = new LinkedHashMap<>();
        for (String genre : reader.getInterests()) {
            mongo.find(Query.query(where("genre").regex(Pattern.compile(Pattern.quote(genre))))
                    .with(Sort.by("title", "_id")).limit(limitPerGenre), BookDocument.class)
                    .forEach(book -> books.putIfAbsent(book.getIsbn(), book));
        }
        return new ArrayList<>(books.values());
    }
}
