package pt.psoft.g1.psoftg1.genremanagement.infrastructure.repositories.impl;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreConsolidationRepository;

public interface SpringDataGenreConsolidationRepository
        extends GenreConsolidationRepository, CrudRepository<GenreConsolidation, UUID> {

    @Override
    @Query("SELECT c FROM GenreConsolidation c WHERE c.sagaId = :sagaId")
    Optional<GenreConsolidation> findBySagaId(@Param("sagaId") UUID sagaId);

    @Override
    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM GenreConsolidation c "
            + "WHERE c.status = pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidationStatus.PENDING "
            + "AND (c.sourceGenre IN (:sourceGenre, :targetGenre) OR c.targetGenre IN (:sourceGenre, :targetGenre))")
    boolean existsPendingInvolving(@Param("sourceGenre") String sourceGenre, @Param("targetGenre") String targetGenre);

    @Override
    @Query(value = "SELECT * FROM genre_consolidations "
            + "WHERE status = 'PENDING' AND deadline < :now "
            + "ORDER BY deadline ASC "
            + "LIMIT :limit "
            + "FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<GenreConsolidation> findOverdueLocked(@Param("now") Instant now, @Param("limit") int limit);
}
