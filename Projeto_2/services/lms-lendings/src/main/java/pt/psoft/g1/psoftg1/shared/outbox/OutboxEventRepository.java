package pt.psoft.g1.psoftg1.shared.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    /**
     * Selects a batch of ready PENDING events using row-level FOR UPDATE SKIP LOCKED
     * so multiple replicas of the same service do not contend or double-publish the same row (TM-04).
     */
    @Query(
        value = "SELECT * FROM outbox_events "
              + "WHERE status = 'PENDING' AND next_attempt_at <= :now "
              + "ORDER BY created_at ASC "
              + "LIMIT :batchSize "
              + "FOR UPDATE SKIP LOCKED",
        nativeQuery = true
    )
    List<OutboxEvent> findReadyForPublishLocked(@Param("now") Instant now, @Param("batchSize") int batchSize);

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatus status);

    List<OutboxEvent> findByEventTypeOrderByCreatedAtAsc(String eventType);

    long countByStatus(OutboxStatus status);

    @Query("SELECT MIN(e.createdAt) FROM OutboxEvent e WHERE e.status = :status")
    Instant findOldestCreatedAt(@Param("status") OutboxStatus status);

    @Modifying
    @Query("DELETE FROM OutboxEvent e "
            + "WHERE e.status = pt.psoft.g1.psoftg1.shared.outbox.OutboxStatus.PUBLISHED AND e.publishedAt < :cutoff")
    int deletePublishedBefore(@Param("cutoff") Instant cutoff);
}
