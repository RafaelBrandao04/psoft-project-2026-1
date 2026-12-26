package pt.psoft.g1.psoftg1.genremanagement.repositories;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;

public interface GenreConsolidationRepository {

    GenreConsolidation save(GenreConsolidation consolidation);

    Optional<GenreConsolidation> findBySagaId(UUID sagaId);

    /** True when a PENDING consolidation already uses one of the two genres, as source or as target. */
    boolean existsPendingInvolving(String sourceGenre, String targetGenre);

    /** PENDING Sagas past their deadline, locked with SKIP LOCKED so two replicas never cancel the same one. */
    List<GenreConsolidation> findOverdueLocked(Instant now, int limit);
}
