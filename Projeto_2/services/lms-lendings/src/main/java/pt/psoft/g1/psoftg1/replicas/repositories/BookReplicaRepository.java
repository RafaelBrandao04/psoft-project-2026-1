package pt.psoft.g1.psoftg1.replicas.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.replicas.model.BookReplica;

import java.util.Optional;

public interface BookReplicaRepository extends JpaRepository<BookReplica, String> {

    /** Serialises the lendings of one book, so two requests never take the same copy. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookReplica b where b.isbn = :isbn")
    Optional<BookReplica> findForUpdate(@Param("isbn") String isbn);
}
