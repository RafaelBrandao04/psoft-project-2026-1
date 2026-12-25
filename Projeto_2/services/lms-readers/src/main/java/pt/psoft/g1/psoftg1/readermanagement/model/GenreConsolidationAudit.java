package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Audit record of reader interests modified by an RF1 genre consolidation Saga,
 * enabling exact semantic compensation (Saga Rule #5: only compensate readers actually changed).
 */
@Entity
@Table(name = "genre_consolidation_audit")
@Getter
public class GenreConsolidationAudit {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "saga_id", nullable = false)
    private UUID sagaId;

    @Column(name = "reader_id", nullable = false)
    private UUID readerId;

    @Column(name = "source_genre", nullable = false)
    private String sourceGenre;

    @Column(name = "target_genre", nullable = false)
    private String targetGenre;

    @Column(name = "target_already_present", nullable = false)
    private boolean targetAlreadyPresent;

    @Column(name = "compensated", nullable = false)
    private boolean compensated;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected GenreConsolidationAudit() {
    }

    public GenreConsolidationAudit(UUID sagaId, UUID readerId, String sourceGenre, String targetGenre,
                                   boolean targetAlreadyPresent) {
        this.id = UUID.randomUUID();
        this.sagaId = sagaId;
        this.readerId = readerId;
        this.sourceGenre = sourceGenre;
        this.targetGenre = targetGenre;
        this.targetAlreadyPresent = targetAlreadyPresent;
        this.compensated = false;
        this.createdAt = Instant.now();
    }

    public void markCompensated() {
        this.compensated = true;
    }
}
