package pt.psoft.g1.psoftg1.replicas.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.replicas.model.BookCopyReplica;

import java.util.List;
import java.util.Optional;

public interface BookCopyReplicaRepository extends JpaRepository<BookCopyReplica, String> {

    /** Serialises the events of one copy, so two replicas never compare its version at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BookCopyReplica c where c.copyId = :copyId")
    Optional<BookCopyReplica> findForUpdate(@Param("copyId") String copyId);

    List<BookCopyReplica> findByIsbnOrderByCopyId(String isbn);
}
