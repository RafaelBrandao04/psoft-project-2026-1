package pt.psoft.g1.psoftg1.readermanagement.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLendingGenreAudit;

import java.util.List;
import java.util.UUID;

public interface ReaderLendingGenreAuditRepository extends JpaRepository<ReaderLendingGenreAudit, UUID> {

    List<ReaderLendingGenreAudit> findBySagaId(UUID sagaId);
}
