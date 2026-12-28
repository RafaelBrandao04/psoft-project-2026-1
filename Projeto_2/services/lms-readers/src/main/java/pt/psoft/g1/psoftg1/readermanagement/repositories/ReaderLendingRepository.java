package pt.psoft.g1.psoftg1.readermanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLending;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingCount;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReaderLendingRepository extends JpaRepository<ReaderLending, String> {

    /** Two events of the same lending may arrive together: the second insert waits and then does nothing. */
    @Modifying
    @Query(nativeQuery = true, value = "INSERT INTO reader_lendings (lending_number, reader_number) "
            + "VALUES (:lendingNumber, :readerNumber) ON CONFLICT DO NOTHING")
    int insertIfAbsent(@Param("lendingNumber") String lendingNumber, @Param("readerNumber") String readerNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM ReaderLending l WHERE l.lendingNumber = :lendingNumber")
    Optional<ReaderLending> findForUpdate(@Param("lendingNumber") String lendingNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM ReaderLending l WHERE l.lossSagaId = :sagaId")
    Optional<ReaderLending> findByLossSagaForUpdate(@Param("sagaId") UUID sagaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM ReaderLending l WHERE LOWER(l.genre) = LOWER(:genre) ORDER BY l.lendingNumber")
    List<ReaderLending> findByGenreForUpdate(@Param("genre") String genre);

    @Query("SELECT l FROM ReaderLending l WHERE l.readerNumber = :readerNumber AND l.isbn = :isbn "
            + "AND l.startDate IS NOT NULL ORDER BY l.startDate, l.lendingNumber")
    List<ReaderLending> findByReaderAndIsbn(@Param("readerNumber") String readerNumber, @Param("isbn") String isbn);

    @Query("SELECT NEW pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingCount(r.readerNumber.readerNumber, COUNT(l)) "
            + "FROM ReaderLending l JOIN ReaderDetails r ON r.readerNumber.readerNumber = l.readerNumber "
            + "WHERE l.startDate IS NOT NULL "
            + "GROUP BY r.readerNumber.readerNumber ORDER BY COUNT(l) DESC, r.readerNumber.readerNumber")
    List<ReaderLendingCount> findTopReaders(Pageable pageable);

    @Query("SELECT NEW pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingCount(r.readerNumber.readerNumber, COUNT(l)) "
            + "FROM ReaderLending l JOIN ReaderDetails r ON r.readerNumber.readerNumber = l.readerNumber "
            + "WHERE l.genre = :genre AND l.startDate BETWEEN :startDate AND :endDate "
            + "GROUP BY r.readerNumber.readerNumber ORDER BY COUNT(l) DESC, r.readerNumber.readerNumber")
    List<ReaderLendingCount> findTopReadersByGenre(@Param("genre") String genre,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);
}
