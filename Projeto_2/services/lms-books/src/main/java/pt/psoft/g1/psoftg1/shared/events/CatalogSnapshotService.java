package pt.psoft.g1.psoftg1.shared.events;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.repositories.AuthorRepository;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.featurerelease.repositories.FeatureReleaseRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.BookCopyRepository;

import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Republishes the current state of the whole catalogue through the Outbox, so an empty or rebuilt read model catches
 * up (TM-01: "projeção a reconstruir"). Safe to repeat: the query side ignores what is not newer than what it holds.
 */
@Service
@RequiredArgsConstructor
public class CatalogSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(CatalogSnapshotService.class);

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final BookCopyRepository copyRepository;
    private final FeatureReleaseRepository featureReleaseRepository;
    private final CatalogEventPublisher eventPublisher;

    public record Snapshot(int authors, int books, int copies, int featureReleases) {
    }

    @Transactional
    public Snapshot republishAll() {
        List<Author> authors = StreamSupport.stream(authorRepository.findAll().spliterator(), false).toList();
        // Updates, not creations: for every consumer a snapshot is the current state of something that already exists
        authors.forEach(eventPublisher::authorUpdated);
        List<Book> books = bookRepository.findAll();
        books.forEach(eventPublisher::bookUpdated);
        List<BookCopy> copies = copyRepository.findAll();
        copies.forEach(copy -> eventPublisher.copyStatusChanged(copy, "SNAPSHOT", null));
        // The releases too: a rebuilt read model must not show a feature to an audience it was withdrawn from
        List<FeatureRelease> releases = featureReleaseRepository.findAllByOrderByFeature();
        releases.forEach(eventPublisher::featureReleaseChanged);

        Snapshot snapshot = new Snapshot(authors.size(), books.size(), copies.size(), releases.size());
        log.info("[BOOKS] Catalogue republished to the read model: {}", snapshot);
        return snapshot;
    }
}
