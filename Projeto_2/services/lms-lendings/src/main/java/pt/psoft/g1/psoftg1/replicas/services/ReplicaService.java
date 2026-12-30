package pt.psoft.g1.psoftg1.replicas.services;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.replicas.model.BookCopyReplica;
import pt.psoft.g1.psoftg1.replicas.model.BookReplica;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.BookCopyReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.time.Instant;
import java.util.Optional;

/**
 * Keeps the local replicas of readers, books and copies (CQRS projections fed by events). Each update applies only
 * newer state, so duplicated and out-of-order events change nothing. Runs in the consumer's transaction.
 *
 * <p>Two replicas of this service may handle two events of the same entity at the same time. Books and copies are read
 * with the row locked, so the second one compares its version with the state the first one left. Readers have a
 * {@code @Version}: the second one fails and the event is handled again. New rows are always inserted ({@code persist}):
 * if another replica created the row meanwhile, the insert fails and the event is handled again as an update.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ReplicaService {

    private final ReaderReplicaRepository readerRepository;
    private final BookReplicaRepository bookRepository;
    private final BookCopyReplicaRepository copyRepository;
    private final EntityManager entityManager;

    public boolean applyReader(String readerNumber, String username, String fullName, String membershipStatus,
            boolean blockedForLending, Instant occurredAt) {
        ReaderReplica reader = readerRepository.findById(requireKey(readerNumber, "readerNumber"))
                .orElseGet(() -> new ReaderReplica(readerNumber));
        boolean applied = reader.apply(username, fullName, membershipStatus, blockedForLending, occurredAt);
        if (applied) {
            readerRepository.save(reader);
        }
        return applied;
    }

    public boolean applyBook(String isbn, String title, String genre, Long version) {
        Optional<BookReplica> known = bookRepository.findForUpdate(requireKey(isbn, "isbn"));
        BookReplica book = known.orElseGet(() -> new BookReplica(isbn));
        boolean applied = book.apply(title, genre, requireVersion(version, "book " + isbn));
        if (applied && known.isEmpty()) {
            entityManager.persist(book);
        }
        return applied;
    }

    public boolean applyCopy(String copyId, String isbn, String status, Long version) {
        Optional<BookCopyReplica> known = copyRepository.findForUpdate(requireKey(copyId, "copyId"));
        BookCopyReplica copy = known.orElseGet(() -> new BookCopyReplica(copyId, requireKey(isbn, "isbn")));
        boolean applied = copy.apply(status, requireVersion(version, "copy " + copyId));
        if (applied && known.isEmpty()) {
            entityManager.persist(copy);
        }
        return applied;
    }

    private static String requireKey(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Event without " + field);
        }
        return value;
    }

    private static long requireVersion(Long version, String what) {
        if (version == null) {
            throw new IllegalArgumentException("Event of " + what + " without version");
        }
        return version;
    }
}
