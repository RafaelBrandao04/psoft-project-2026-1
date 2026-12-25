package pt.psoft.g1.psoftg1.shared.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @Query(
        value = "SELECT * FROM outbox_events "
              + "WHERE status = 'PENDING' AND next_attempt_at <= :now "
              + "ORDER BY created_at ASC "
              + "LIMIT :batchSize "
              + "FOR UPDATE SKIP LOCKED",
        nativeQuery = true
    )
    List<OutboxEvent> findReadyForPublishLocked(@Param("now") Instant now, @Param("batchSize") int batchSize);

    List<OutboxEvent> findByEventTypeOrderByCreatedAtAsc(String eventType);
}
