package pt.psoft.g1.psoftg1.readermanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSagaStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReaderClosureSagaRepository extends JpaRepository<ReaderClosureSaga, UUID> {

    boolean existsByReaderNumberAndStatus(String readerNumber, ReaderClosureSagaStatus status);

    /**
     * Locks the Saga row during reply handling to prevent optimistic-lock retries under parallel fan-in
     * and keep a consistent saga -> reader lock order with cancelOverdue.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ReaderClosureSaga s WHERE s.sagaId = :sagaId")
    Optional<ReaderClosureSaga> findBySagaIdForUpdate(@Param("sagaId") UUID sagaId);

    /**
     * Selects PENDING RF2 Sagas past their deadline using SKIP LOCKED so multiple replicas never cancel the same Saga.
     * Uses strict '<' to match ReaderClosureSaga.isOverdue(Instant now).
     */
    @Query(
        value = "SELECT * FROM reader_closure_sagas "
              + "WHERE status = 'PENDING' AND deadline < :now "
              + "ORDER BY deadline ASC "
              + "LIMIT :batchSize "
              + "FOR UPDATE SKIP LOCKED",
        nativeQuery = true
    )
    List<ReaderClosureSaga> findOverdueLocked(@Param("now") Instant now, @Param("batchSize") int batchSize);
}
