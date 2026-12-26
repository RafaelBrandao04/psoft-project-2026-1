package pt.psoft.g1.psoftg1.inventorymanagement.repositories;

import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;

import java.util.List;
import java.util.Optional;

public interface BookCopyRepository {

    BookCopy save(BookCopy copy);

    Optional<BookCopy> findByCopyId(String copyId);

    /** The copy, locked until the end of the transaction: changes to one copy are applied one after the other. */
    Optional<BookCopy> findByCopyIdForUpdate(String copyId);

    List<BookCopy> findByIsbn(String isbn);

    long countByIsbn(String isbn);

    List<BookCopy> findAll();
}
