package pt.psoft.g1.psoftg1.shared.events;

import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.featurerelease.repositories.FeatureReleaseRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;

import java.util.List;
import java.util.function.Consumer;

/**
 * Republishes the current state of the whole catalogue through the Outbox, so an empty or rebuilt read model catches
 * up (TM-01: "projeção a reconstruir"). Safe to repeat: the query side ignores what is not newer than what it holds.
 * <p>
 * Page by page, each in its own transaction, because each event flushes the persistence context, which checks every
 * entity loaded so far: in one transaction the time grew with the square of the catalogue (42 s for 2800 books,
 * measured in the availability campaign, #56) and nothing reached the read model before the end. A failure half way
 * leaves the pages already published, and the retry starts again from the beginning.
 */
@Service
public class CatalogSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(CatalogSnapshotService.class);

    private final EntityManager entityManager;
    private final FeatureReleaseRepository featureReleaseRepository;
    private final CatalogEventPublisher eventPublisher;
    private final TransactionTemplate transaction;
    private final int pageSize;

    public record Snapshot(int authors, int books, int copies, int featureReleases) {
    }

    public CatalogSnapshotService(EntityManager entityManager, FeatureReleaseRepository featureReleaseRepository,
                                  CatalogEventPublisher eventPublisher, PlatformTransactionManager transactionManager,
                                  @Value("${lms.catalog.snapshot.page-size:100}") int pageSize) {
        this.entityManager = entityManager;
        this.featureReleaseRepository = featureReleaseRepository;
        this.eventPublisher = eventPublisher;
        this.transaction = new TransactionTemplate(transactionManager);
        this.pageSize = pageSize;
    }

    public Snapshot republishAll() {
        // Updates, not creations: for every consumer a snapshot is the current state of something that already exists
        int authors = republish(Author.class, "authorNumber", eventPublisher::authorUpdated);
        int books = republish(Book.class, "pk", eventPublisher::bookUpdated);
        int copies = republish(BookCopy.class, "pk", copy -> eventPublisher.copyStatusChanged(copy, "SNAPSHOT", null));
        // The releases too: a rebuilt read model must not show a feature to an audience it was withdrawn from
        Integer releases = transaction.execute(status -> {
            List<FeatureRelease> all = featureReleaseRepository.findAllByOrderByFeature();
            all.forEach(eventPublisher::featureReleaseChanged);
            return all.size();
        });

        Snapshot snapshot = new Snapshot(authors, books, copies, releases == null ? 0 : releases);
        log.info("[BOOKS] Catalogue republished to the read model: {}", snapshot);
        return snapshot;
    }

    /** Publishes every entity of a type in the order of its key, so rows inserted meanwhile do not shift the pages. */
    private <T> int republish(Class<T> type, String key, Consumer<T> publish) {
        String jpql = "SELECT e FROM " + type.getSimpleName() + " e WHERE e." + key + " > :last ORDER BY e." + key;
        int total = 0;
        Object last = -1L;
        while (true) {
            Object after = last;
            List<T> page = transaction.execute(status -> {
                List<T> entities = entityManager.createQuery(jpql, type).setParameter("last", after)
                        .setMaxResults(pageSize).getResultList();
                entities.forEach(publish);
                entityManager.flush();
                entityManager.clear();
                return entities;
            });
            if (page == null || page.isEmpty()) {
                return total;
            }
            total += page.size();
            last = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(page.get(page.size() - 1));
        }
    }
}
