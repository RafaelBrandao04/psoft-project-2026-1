package pt.psoft.g1.psoftg1.inventorymanagement.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.inventorymanagement.model.EarlyReturn;

import java.time.Instant;

public interface EarlyReturnRepository extends JpaRepository<EarlyReturn, String> {

    /** Returns how many rows it deleted: 1 when the lending had already ended. */
    @Modifying
    @Query("DELETE FROM EarlyReturn r WHERE r.lendingNumber = :lendingNumber")
    int deleteByLendingNumber(@Param("lendingNumber") String lendingNumber);

    @Modifying
    @Query("DELETE FROM EarlyReturn r WHERE r.receivedAt < :cutoff")
    int deleteReceivedBefore(@Param("cutoff") Instant cutoff);
}
