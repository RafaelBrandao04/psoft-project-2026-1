package pt.psoft.g1.psoftg1.lendingmanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.lendingmanagement.model.BookCopyLoss;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookCopyLossRepository extends JpaRepository<BookCopyLoss, UUID> {

    /** Serialises the two replies of a Saga: they arrive in parallel, possibly at different replicas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from BookCopyLoss l where l.sagaId = :sagaId")
    Optional<BookCopyLoss> findForUpdate(@Param("sagaId") UUID sagaId);

    /** SKIP LOCKED: every replica looks for overdue Sagas, but only one cancels each of them. */
    @Query(value = "SELECT * FROM book_copy_losses WHERE status = 'PENDING' AND deadline < :now "
            + "ORDER BY deadline ASC LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<BookCopyLoss> findOverdueLocked(@Param("now") Instant now, @Param("limit") int limit);
}
