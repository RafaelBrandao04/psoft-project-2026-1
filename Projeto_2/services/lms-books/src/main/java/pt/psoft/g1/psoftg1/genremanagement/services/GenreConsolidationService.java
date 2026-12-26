package pt.psoft.g1.psoftg1.genremanagement.services;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreConsolidationRepository;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

/**
 * RF1 — consolidate a redundant genre into another one, as a choreographed Saga with lms-readers.
 * <ol>
 * <li>{@link #start}: validates, records the Saga as PENDING and publishes GenreConsolidationRequested through the
 * Outbox, in one local transaction. The catalogue is not touched yet.</li>
 * <li>lms-readers moves the readers' interests and answers GenreConsolidationReadersUpdated or ...Failed.</li>
 * <li>{@link #onReadersUpdated}: reclassifies the books, removes the redundant genre and completes the Saga.
 * {@link #onReadersFailed}: fails the Saga; lms-readers already rolled back, so nothing is compensated.</li>
 * <li>{@link #cancelOverdue}: lms-books, the service that waits, cancels Sagas with no reply before the deadline and
 * publishes GenreConsolidationCancelled; lms-readers undoes its step only if it had applied it.</li>
 * </ol>
 */
@Service
public class GenreConsolidationService {

    private static final Logger log = LoggerFactory.getLogger(GenreConsolidationService.class);

    static final String AGGREGATE_TYPE = "GenreConsolidationSaga";
    static final String REQUESTED = "GenreConsolidationRequested";
    static final String CANCELLED = "GenreConsolidationCancelled";
    static final String CONSOLIDATED = "GenreConsolidated";
    static final String TIMEOUT_REASON = "SAGA_TIMEOUT";

    private final GenreConsolidationRepository consolidationRepository;
    private final GenreRepository genreRepository;
    private final BookRepository bookRepository;
    private final OutboxWriter outboxWriter;
    private final CatalogEventPublisher catalogEvents;
    private final RabbitmqProperties.RoutingKeys routingKeys;
    private final Duration timeout;
    private final int overdueBatchSize;

    public GenreConsolidationService(
            GenreConsolidationRepository consolidationRepository,
            GenreRepository genreRepository,
            BookRepository bookRepository,
            OutboxWriter outboxWriter,
            CatalogEventPublisher catalogEvents,
            RabbitmqProperties rabbitmqProperties,
            @Value("${lms.sagas.genre-consolidation.timeout:60s}") Duration timeout,
            @Value("${lms.sagas.genre-consolidation.batch-size:20}") int overdueBatchSize) {
        this.consolidationRepository = consolidationRepository;
        this.genreRepository = genreRepository;
        this.bookRepository = bookRepository;
        this.outboxWriter = outboxWriter;
        this.catalogEvents = catalogEvents;
        this.routingKeys = rabbitmqProperties.getRoutingKeys();
        this.timeout = timeout;
        this.overdueBatchSize = overdueBatchSize > 0 ? overdueBatchSize : 20;
    }

    /**
     * Starts the Saga. Both genres are locked (in a fixed order, to avoid deadlocks) so that two concurrent requests
     * on the same genres are serialised and only one of them finds no PENDING consolidation.
     */
    @Transactional
    public GenreConsolidation start(String sourceGenre, String targetGenre) {
        String source = requireName(sourceGenre, "sourceGenre");
        String target = requireName(targetGenre, "targetGenre");
        if (source.equalsIgnoreCase(target)) {
            throw new IllegalArgumentException("A genre cannot be consolidated into itself");
        }
        boolean sourceFirst = source.compareTo(target) <= 0;
        lockGenre(sourceFirst ? source : target);
        lockGenre(sourceFirst ? target : source);

        if (consolidationRepository.existsPendingInvolving(source, target)) {
            throw new ConflictException("A consolidation involving '" + source + "' or '" + target
                    + "' is still pending");
        }

        GenreConsolidation saga = consolidationRepository.save(
                new GenreConsolidation(UUID.randomUUID(), source, target, Instant.now(), timeout));
        outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), REQUESTED,
                routingKeys.getGenreConsolidationRequested(), saga.getSagaId(), sagaPayload(saga));
        log.info("[BOOKS-RF1] Saga {} started: '{}' -> '{}' (deadline {})",
                saga.getSagaId(), source, target, saga.getDeadline());
        return saga;
    }

    @Transactional(readOnly = true)
    public GenreConsolidation findBySagaId(UUID sagaId) {
        return consolidationRepository.findBySagaId(sagaId)
                .orElseThrow(() -> new NotFoundException(GenreConsolidation.class, sagaId.toString()));
    }

    /** lms-readers moved the interests. Runs inside the consumer's idempotent transaction. */
    @Transactional
    public void onReadersUpdated(UUID sagaId, int readersUpdated) {
        Optional<GenreConsolidation> found = consolidationRepository.findBySagaId(sagaId);
        if (found.isEmpty()) {
            log.warn("[BOOKS-RF1] Reply for unknown Saga {} ignored", sagaId);
            return;
        }
        GenreConsolidation saga = found.get();
        switch (saga.getStatus()) {
            case PENDING -> applyCatalogueStep(saga, readersUpdated);
            case CANCELLED -> {
                // The confirmation arrived after the timeout: lms-readers changed the interests after lms-books gave
                // up, so it is asked again to undo them. Its revert is idempotent.
                enqueueCancelled(saga, "LATE_CONFIRMATION_AFTER_" + TIMEOUT_REASON);
                log.warn("[BOOKS-RF1] Late confirmation for cancelled Saga {}: compensation sent again", sagaId);
            }
            default -> log.info("[BOOKS-RF1] Reply for Saga {} in state {} ignored", sagaId, saga.getStatus());
        }
    }

    /** lms-readers refused its step and rolled it back, so only the Saga state changes. */
    @Transactional
    public void onReadersFailed(UUID sagaId, String reason) {
        consolidationRepository.findBySagaId(sagaId).ifPresentOrElse(saga -> {
            if (saga.isPending()) {
                saga.fail(reason, Instant.now());
                consolidationRepository.save(saga);
                log.warn("[BOOKS-RF1] Saga {} failed in lms-readers: {}", sagaId, reason);
            } else {
                log.info("[BOOKS-RF1] Failure for Saga {} in state {} ignored", sagaId, saga.getStatus());
            }
        }, () -> log.warn("[BOOKS-RF1] Failure for unknown Saga {} ignored", sagaId));
    }

    /** Cancels the PENDING Sagas whose deadline passed and asks lms-readers to undo its step. */
    @Transactional
    public int cancelOverdue(Instant now) {
        List<GenreConsolidation> overdue = consolidationRepository.findOverdueLocked(now, overdueBatchSize);
        for (GenreConsolidation saga : overdue) {
            saga.cancel(TIMEOUT_REASON, now);
            consolidationRepository.save(saga);
            enqueueCancelled(saga, TIMEOUT_REASON);
            log.warn("[BOOKS-RF1] Saga {} cancelled: no reply from lms-readers before {}",
                    saga.getSagaId(), saga.getDeadline());
        }
        return overdue.size();
    }

    private void applyCatalogueStep(GenreConsolidation saga, int readersUpdated) {
        Optional<Genre> target = genreRepository.findByString(saga.getTargetGenre());
        if (target.isEmpty()) {
            // Cannot happen through the API (genres are not deleted while a Saga uses them), but if it does the
            // catalogue step is impossible and lms-readers must undo its own.
            saga.cancel("TARGET_GENRE_NOT_FOUND", Instant.now());
            consolidationRepository.save(saga);
            enqueueCancelled(saga, "TARGET_GENRE_NOT_FOUND");
            return;
        }
        int moved = genreRepository.findByString(saga.getSourceGenre())
                .map(source -> {
                    List<String> movedIsbns = bookRepository.findIsbnsByGenre(source);
                    int count = bookRepository.reassignGenre(source, target.get());
                    genreRepository.delete(source);
                    // Each reclassified book is published with its new version, so the read model (TM-01) follows.
                    movedIsbns.forEach(isbn -> bookRepository.findByIsbn(isbn).ifPresent(catalogEvents::bookUpdated));
                    return count;
                })
                .orElse(0);
        saga.complete(moved, readersUpdated, Instant.now());
        consolidationRepository.save(saga);

        Map<String, Object> payload = sagaPayload(saga);
        payload.put("booksReclassified", moved);
        payload.put("readersUpdated", readersUpdated);
        outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), CONSOLIDATED,
                routingKeys.getGenreConsolidated(), saga.getSagaId(), payload);
        log.info("[BOOKS-RF1] Saga {} completed: {} book(s) moved from '{}' to '{}', {} reader(s) updated",
                saga.getSagaId(), moved, saga.getSourceGenre(), saga.getTargetGenre(), readersUpdated);
    }

    private void enqueueCancelled(GenreConsolidation saga, String reason) {
        Map<String, Object> payload = sagaPayload(saga);
        payload.put("reason", reason);
        outboxWriter.enqueue(AGGREGATE_TYPE, saga.getSagaId().toString(), CANCELLED,
                routingKeys.getGenreConsolidationCancelled(), saga.getSagaId(), payload);
    }

    private void lockGenre(String name) {
        genreRepository.findByStringForUpdate(name)
                .orElseThrow(() -> new NotFoundException("Genre not found: " + name));
    }

    private static Map<String, Object> sagaPayload(GenreConsolidation saga) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", saga.getSagaId().toString());
        payload.put("sourceGenre", saga.getSourceGenre());
        payload.put("targetGenre", saga.getTargetGenre());
        return payload;
    }

    private static String requireName(String name, String field) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return name.trim();
    }
}
