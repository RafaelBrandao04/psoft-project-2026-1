package pt.psoft.g1.psoftg1.replicas.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;

import java.util.Optional;

public interface ReaderReplicaRepository extends JpaRepository<ReaderReplica, String> {

    /** Serialises the lendings, renewals and RF2 steps of one reader (limit of active lendings, closure hold). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReaderReplica r where r.readerNumber = :readerNumber")
    Optional<ReaderReplica> findForUpdate(@Param("readerNumber") String readerNumber);

    Optional<ReaderReplica> findByUsername(String username);
}
