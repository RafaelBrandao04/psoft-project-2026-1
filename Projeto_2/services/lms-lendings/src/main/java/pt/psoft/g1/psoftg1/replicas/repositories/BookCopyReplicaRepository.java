package pt.psoft.g1.psoftg1.replicas.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.psoft.g1.psoftg1.replicas.model.BookCopyReplica;

import java.util.List;

public interface BookCopyReplicaRepository extends JpaRepository<BookCopyReplica, String> {

    List<BookCopyReplica> findByIsbnOrderByCopyId(String isbn);
}
