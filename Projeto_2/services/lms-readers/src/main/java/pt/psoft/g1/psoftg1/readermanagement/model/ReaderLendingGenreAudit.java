package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.UUID;

/** Genre a lending had before an RF1 Saga changed it, so that a compensation restores exactly those lendings. */
@Entity
@Table(name = "reader_lending_genre_audit")
@Getter
public class ReaderLendingGenreAudit {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "saga_id", nullable = false)
    private UUID sagaId;

    @Column(name = "lending_number", nullable = false)
    private String lendingNumber;

    @Column(name = "source_genre", nullable = false)
    private String sourceGenre;

    @Column(name = "target_genre", nullable = false)
    private String targetGenre;

    protected ReaderLendingGenreAudit() {
        // for ORM only
    }

    public ReaderLendingGenreAudit(UUID sagaId, String lendingNumber, String sourceGenre, String targetGenre) {
        this.id = UUID.randomUUID();
        this.sagaId = sagaId;
        this.lendingNumber = lendingNumber;
        this.sourceGenre = sourceGenre;
        this.targetGenre = targetGenre;
    }
}
