package pt.psoft.g1.psoftg1.replicas.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationRanking.Candidate;
import pt.psoft.g1.psoftg1.replicas.model.BookReplica;

import java.util.List;
import java.util.Optional;

public interface BookReplicaRepository extends JpaRepository<BookReplica, String> {

    /** Serialises the lendings of one book, so two requests never take the same copy, and the events of that book. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookReplica b where b.isbn = :isbn")
    Optional<BookReplica> findForUpdate(@Param("isbn") String isbn);

    /** Books with a copy that is neither lost nor lent, and how many times each one was lent. */
    @Query("select new pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationRanking$Candidate("
            + "b.isbn, b.title, b.genre, (select count(l) from Lending l where l.isbn = b.isbn)) from BookReplica b "
            + "where exists (select 1 from BookCopyReplica c where c.isbn = b.isbn and c.status <> 'LOST' "
            + "and not exists (select 1 from Lending a where a.copyId = c.copyId and a.outcome is null))")
    List<Candidate> findLendable();
}
