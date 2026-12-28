package pt.psoft.g1.psoftg1.shared.events;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.shared.model.EntityWithPhoto;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.util.List;
import java.util.UUID;

/**
 * Publishes the catalogue events through the Transactional Outbox, in the caller's transaction (TM-01, TM-04): the
 * change and its event commit together or not at all. Every event carries the full state and the aggregate version,
 * so the query side can apply them idempotently and in any order.
 */
@Component
@RequiredArgsConstructor
public class CatalogEventPublisher {

    @PersistenceContext
    private EntityManager entityManager;

    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    @Transactional(propagation = Propagation.MANDATORY)
    public void bookCreated(Book book) {
        publishBook(book, CatalogEvents.BOOK_CREATED, keys().getBookCreated());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void bookUpdated(Book book) {
        publishBook(book, CatalogEvents.BOOK_UPDATED, keys().getBookUpdated());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void authorCreated(Author author) {
        publishAuthor(author, CatalogEvents.AUTHOR_CREATED, keys().getAuthorCreated());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void authorUpdated(Author author) {
        publishAuthor(author, CatalogEvents.AUTHOR_UPDATED, keys().getAuthorUpdated());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void copyAdded(BookCopy copy) {
        publishCopy(copy, CatalogEvents.BOOK_COPY_ADDED, keys().getBookCopyAdded(), null, null, null, null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void copyStatusChanged(BookCopy copy, String reason, UUID sagaId) {
        publishCopy(copy, CatalogEvents.BOOK_COPY_STATUS_CHANGED, keys().getBookCopyStatusChanged(), reason, sagaId,
                null, null);
    }

    /** RF3 reply: the copy is now LOST. Also feeds the read model, as it carries the new state and version. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void copyMarkedLost(BookCopy copy, UUID sagaId) {
        publishCopy(copy, CatalogEvents.BOOK_COPY_MARKED_LOST, keys().getBookCopyMarkedLost(), "LOSS_REPORTED",
                sagaId, Boolean.TRUE, null);
    }

    /** RF3 reply: the copy could not be marked as lost; nothing changed here, so there is nothing to compensate. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void copyMarkLostFailed(UUID sagaId, String isbn, String copyId, String errorReason) {
        BookCopyEventPayload payload = new BookCopyEventPayload(sagaId, isbn, copyId, null, null, null,
                Boolean.FALSE, errorReason, null);
        outboxWriter.enqueue("BookCopy", copyId, CatalogEvents.BOOK_COPY_MARK_LOST_FAILED,
                keys().getBookCopyMarkLostFailed(), sagaId, payload);
    }

    /** Release of a feature (ISSUE-22 / #51): who sees it, with the version of the change. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void featureReleaseChanged(FeatureRelease release) {
        entityManager.flush();
        FeatureReleaseEventPayload payload = new FeatureReleaseEventPayload(release.getFeature(),
                release.getStage().name(), List.copyOf(release.getInternalUsers()),
                List.copyOf(release.getBetaUsers()), release.getChangedBy(), release.getChangedAt(),
                release.getReason(), release.getVersion());
        outboxWriter.enqueue("FeatureRelease", release.getFeature(), CatalogEvents.FEATURE_RELEASE_CHANGED,
                keys().getFeatureReleaseChanged(), null, payload);
    }

    private void publishBook(Book book, String eventType, String routingKey) {
        entityManager.flush(); // the version is only incremented when the change is flushed
        BookEventPayload payload = new BookEventPayload(
                book.getIsbn(),
                book.getTitle().toString(),
                book.getDescription(),
                book.getGenre().toString(),
                book.getAuthors().stream().map(Author::getAuthorNumber).toList(),
                book.getAuthors().stream()
                        .map(a -> new BookEventPayload.AuthorRef(a.getAuthorNumber(), a.getName())).toList(),
                photoOf(book),
                book.getVersion());
        outboxWriter.enqueue("Book", book.getIsbn(), eventType, routingKey, null, payload);
    }

    private void publishAuthor(Author author, String eventType, String routingKey) {
        entityManager.flush();
        AuthorEventPayload payload = new AuthorEventPayload(author.getAuthorNumber(), author.getName(),
                author.getBio(), photoOf(author), author.getVersion());
        outboxWriter.enqueue("Author", String.valueOf(author.getAuthorNumber()), eventType, routingKey, null,
                payload);
    }

    private void publishCopy(BookCopy copy, String eventType, String routingKey, String reason, UUID sagaId,
            Boolean markedLost, String errorReason) {
        entityManager.flush();
        BookCopyEventPayload payload = new BookCopyEventPayload(sagaId, copy.getIsbn(), copy.getCopyId(),
                copy.getStatus().name(), copy.getVersion(), reason, markedLost, errorReason, copy.getLendingNumber());
        outboxWriter.enqueue("BookCopy", copy.getCopyId(), eventType, routingKey, sagaId, payload);
    }

    private static String photoOf(EntityWithPhoto entity) {
        return entity.getPhoto() == null ? null : entity.getPhoto().getPhotoFile();
    }

    private RabbitmqProperties.RoutingKeys keys() {
        return rabbitmqProperties.getRoutingKeys();
    }
}
