package pt.psoft.g1.psoftg1.inventorymanagement.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.model.EarlyReturn;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.BookCopyRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.EarlyReturnRepository;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Inventory of book copies (command side). Every change is published through the Outbox in the same transaction, so
 * the read model and lms-lendings learn about it (TM-04).
 */
@Service
@RequiredArgsConstructor
public class BookCopyService {

    private static final Logger log = LoggerFactory.getLogger(BookCopyService.class);

    private final BookRepository bookRepository;
    private final BookCopyRepository copyRepository;
    private final CatalogEventPublisher eventPublisher;
    private final EarlyReturnRepository earlyReturns;

    /** Registers a new copy of an existing book. The book row is locked so concurrent requests get distinct ids. */
    @Transactional
    public BookCopy addCopy(String isbn) {
        Book book = bookRepository.findByIsbnForUpdate(isbn)
                .orElseThrow(() -> new NotFoundException(Book.class, isbn));
        int sequence = (int) copyRepository.countByIsbn(book.getIsbn()) + 1;
        BookCopy copy = copyRepository.save(new BookCopy(book.getIsbn(), sequence));
        eventPublisher.copyAdded(copy);
        return copy;
    }

    @Transactional(readOnly = true)
    public List<BookCopy> findByIsbn(String isbn) {
        return copyRepository.findByIsbn(isbn);
    }

    /**
     * RF3 step of lms-books: mark the copy as lost and reply BookCopyMarkedLost. A business rejection (unknown copy,
     * lost by another Saga, lent in another lending) propagates, so the caller replies BookCopyMarkLostFailed.
     */
    @Transactional
    public void markLost(UUID sagaId, String isbn, String copyId, String lendingNumber) {
        BookCopy copy = copyRepository.findByCopyIdForUpdate(copyId)
                .filter(c -> isbn == null || isbn.isBlank() || c.getIsbn().equals(isbn))
                .orElseThrow(() -> new NotFoundException("COPY_NOT_FOUND"));
        if (copy.markLost(sagaId, lendingNumber)) {
            copy = copyRepository.save(copy);
            log.info("[BOOKS-RF3] Saga {}: copy {} marked as lost (lending {})", sagaId, copyId, lendingNumber);
        } else {
            log.info("[BOOKS-RF3] Saga {}: copy {} was already marked as lost by this Saga", sagaId, copyId);
        }
        eventPublisher.copyMarkedLost(copy, sagaId);
    }

    /** RF3 compensation: reverts the loss only when this Saga made it; otherwise there is nothing to undo. */
    @Transactional
    public void revertLoss(UUID sagaId, String copyId) {
        copyRepository.findByCopyIdForUpdate(copyId).ifPresentOrElse(copy -> {
            if (copy.revertLoss(sagaId)) {
                BookCopy saved = copyRepository.save(copy);
                eventPublisher.copyStatusChanged(saved, "LOSS_CANCELLED", sagaId);
                log.warn("[BOOKS-RF3] Saga {} cancelled: copy {} back to {}", sagaId, copyId, saved.getStatus());
            } else {
                log.info("[BOOKS-RF3] Saga {} cancelled: copy {} was not lost by it, nothing to compensate",
                        sagaId, copyId);
            }
        }, () -> log.info("[BOOKS-RF3] Saga {} cancelled: copy {} unknown, nothing to compensate", sagaId, copyId));
    }

    /**
     * A lending started with this copy (lms-lendings). Unknown copies are ignored: they are not in this inventory.
     * The start and the end of a lending may arrive in any order; the lock on the copy applies them one at a time.
     */
    @Transactional
    public void lend(String copyId, String lendingNumber, Instant startedAt) {
        copyRepository.findByCopyIdForUpdate(copyId).ifPresentOrElse(copy -> {
            if (earlyReturns.deleteByLendingNumber(lendingNumber) > 0) {
                log.info("[BOOKS] Lending {} of copy {} had already ended: inventory unchanged", lendingNumber, copyId);
                return;
            }
            try {
                if (copy.lend(lendingNumber, startedAt)) {
                    eventPublisher.copyStatusChanged(copyRepository.save(copy), "LENT", null);
                }
            } catch (ConflictException ex) {
                // A fact from lms-lendings cannot be refused; the inconsistency is logged for the librarians.
                log.warn("[BOOKS] Lending {} uses copy {}, which is {}: inventory unchanged",
                        lendingNumber, copyId, copy.getStatus());
            }
        }, () -> log.warn("[BOOKS] Lending {} refers to unknown copy {}", lendingNumber, copyId));
    }

    /** A lending ended (lms-lendings). If its start has not arrived yet, the return is kept until it does. */
    @Transactional
    public void giveBack(String copyId, String lendingNumber) {
        copyRepository.findByCopyIdForUpdate(copyId).ifPresent(copy -> {
            if (copy.giveBack(lendingNumber)) {
                eventPublisher.copyStatusChanged(copyRepository.save(copy), "RETURNED", null);
            } else {
                earlyReturns.save(new EarlyReturn(lendingNumber, copyId, Instant.now()));
            }
        });
    }
}
