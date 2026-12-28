package pt.psoft.g1.psoftg1.lendingmanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumberSequence;

import java.util.Optional;

public interface LendingNumberSequenceRepository extends JpaRepository<LendingNumberSequence, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from LendingNumberSequence s where s.year = :year")
    Optional<LendingNumberSequence> findForUpdate(@Param("year") int year);
}
