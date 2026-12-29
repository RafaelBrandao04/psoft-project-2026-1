package pt.psoft.g1.psoftg1.lendingmanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LendingRepository extends JpaRepository<Lending, Long>, JpaSpecificationExecutor<Lending> {

    Optional<Lending> findByLendingNumber(String lendingNumber);

    /** Serialises the RF3 steps of one lending. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lending l where l.lendingNumber = :lendingNumber")
    Optional<Lending> findForUpdate(@Param("lendingNumber") String lendingNumber);

    List<Lending> findByReaderNumber(String readerNumber);

    /** Pages by key: a lending created meanwhile does not shift them. */
    @Query("select l from Lending l where l.pk > :after order by l.pk")
    List<Lending> findAfter(@Param("after") long after, Pageable pageable);

    @Query("select l from Lending l where l.readerNumber = :readerNumber and l.outcome is null")
    List<Lending> findActiveByReaderNumber(@Param("readerNumber") String readerNumber);

    @Query("select l.copyId from Lending l where l.isbn = :isbn and l.outcome is null")
    List<String> findLentCopyIds(@Param("isbn") String isbn);

    @Query("select l from Lending l where l.outcome is null and l.limitDate < :today order by l.limitDate")
    List<Lending> findOverdue(@Param("today") LocalDate today, Pageable pageable);

    @Query("select l from Lending l where l.outcome is null and l.limitDate < :today and l.overdueNotified = false "
            + "order by l.limitDate")
    List<Lending> findOverdueNotNotified(@Param("today") LocalDate today, Pageable pageable);

    @Query("select avg(l.durationInDays) from Lending l where l.durationInDays is not null")
    Double getAverageDuration();
}
