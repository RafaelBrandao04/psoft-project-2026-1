package pt.psoft.g1.psoftg1.inventorymanagement.infrastructure.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.BookCopyRepository;

import java.util.List;
import java.util.Optional;

public interface SpringDataBookCopyRepository extends BookCopyRepository, CrudRepository<BookCopy, Long> {

    @Override
    @Query("SELECT c FROM BookCopy c WHERE c.copyId = :copyId")
    Optional<BookCopy> findByCopyId(@Param("copyId") String copyId);

    /** Locked, so two events on the same copy (Saga RF3, lendings) are applied one after the other. */
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM BookCopy c WHERE c.copyId = :copyId")
    Optional<BookCopy> findByCopyIdForUpdate(@Param("copyId") String copyId);

    @Override
    @Query("SELECT c FROM BookCopy c WHERE c.isbn = :isbn ORDER BY c.copyId")
    List<BookCopy> findByIsbn(@Param("isbn") String isbn);

    @Override
    @Query("SELECT COUNT(c) FROM BookCopy c WHERE c.isbn = :isbn")
    long countByIsbn(@Param("isbn") String isbn);

    @Override
    @Query("SELECT c FROM BookCopy c ORDER BY c.copyId")
    List<BookCopy> findAll();
}
