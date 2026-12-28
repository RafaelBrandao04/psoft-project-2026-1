package pt.psoft.g1.psoftg1.readermanagement.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReaderRepository extends JpaRepository<ReaderDetails, UUID> {

    @Query("SELECT r FROM ReaderDetails r WHERE r.readerNumber.readerNumber = :readerNumber")
    Optional<ReaderDetails> findByReaderNumber(@Param("readerNumber") String readerNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReaderDetails r WHERE r.readerNumber.readerNumber = :readerNumber")
    Optional<ReaderDetails> findByReaderNumberForUpdate(@Param("readerNumber") String readerNumber);

    Optional<ReaderDetails> findByUsername(String username);

    @Query("SELECT r FROM ReaderDetails r WHERE r.phoneNumber.phoneNumber = :phoneNumber")
    List<ReaderDetails> findByPhoneNumber(@Param("phoneNumber") String phoneNumber);

    List<ReaderDetails> findByFullNameContainingIgnoreCase(String name);

    @Query("SELECT DISTINCT r FROM ReaderDetails r JOIN r.interestList i WHERE LOWER(i) = LOWER(:genreName)")
    List<ReaderDetails> findByInterestIgnoreCase(@Param("genreName") String genreName);
}
