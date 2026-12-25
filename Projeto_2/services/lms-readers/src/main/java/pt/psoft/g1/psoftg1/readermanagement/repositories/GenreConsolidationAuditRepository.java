package pt.psoft.g1.psoftg1.readermanagement.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pt.psoft.g1.psoftg1.readermanagement.model.GenreConsolidationAudit;

import java.util.List;
import java.util.UUID;

@Repository
public interface GenreConsolidationAuditRepository extends JpaRepository<GenreConsolidationAudit, UUID> {

    List<GenreConsolidationAudit> findBySagaIdAndCompensatedFalse(UUID sagaId);
}
