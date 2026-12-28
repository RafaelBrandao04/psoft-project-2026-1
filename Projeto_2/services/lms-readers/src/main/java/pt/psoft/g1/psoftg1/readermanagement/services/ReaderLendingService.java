package pt.psoft.g1.psoftg1.readermanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLending;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLendingGenreAudit;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderLendingGenreAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderLendingRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** Keeps the local copy of the lendings and answers the P1 queries that need it, without calling lms-lendings. */
@Service
@RequiredArgsConstructor
public class ReaderLendingService {

    private static final Pageable TOP_5 = PageRequest.of(0, 5);

    private final ReaderLendingRepository lendingRepo;
    private final ReaderLendingGenreAuditRepository genreAuditRepo;
    private final ReaderRepository readerRepo;

    /** Applies one event to the copy of its lending. Runs inside the transaction of the event consumer. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void apply(String lendingNumber, String readerNumber, Consumer<ReaderLending> change) {
        if (lendingNumber.isBlank() || readerNumber.isBlank()) {
            throw new IllegalArgumentException("Lending events require lendingNumber and readerNumber");
        }
        lendingRepo.insertIfAbsent(lendingNumber, readerNumber);
        change.accept(lendingRepo.findForUpdate(lendingNumber).orElseThrow());
    }

    /**
     * RF3: the copy ends when the loss is reported and goes on again if the Saga is cancelled. lms-lendings publishes
     * no event when the Saga completes, and none is needed: a reported loss that is not cancelled is a lost copy.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registerLoss(UUID sagaId, String lendingNumber, String readerNumber, LocalDate lostDate) {
        apply(lendingNumber, readerNumber, lending -> lending.registerLoss(sagaId, lostDate));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revertLoss(UUID sagaId) {
        lendingRepo.findByLossSagaForUpdate(sagaId).ifPresent(ReaderLending::revertLoss);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void consolidateGenre(UUID sagaId, String sourceGenre, String targetGenre) {
        for (ReaderLending lending : lendingRepo.findByGenreForUpdate(sourceGenre)) {
            genreAuditRepo.save(new ReaderLendingGenreAudit(
                    sagaId, lending.getLendingNumber(), lending.getGenre(), targetGenre));
            lending.changeGenre(targetGenre);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revertGenreConsolidation(UUID sagaId) {
        List<ReaderLendingGenreAudit> audits = genreAuditRepo.findBySagaId(sagaId);
        for (ReaderLendingGenreAudit audit : audits) {
            lendingRepo.findForUpdate(audit.getLendingNumber())
                    .filter(lending -> audit.getTargetGenre().equals(lending.getGenre()))
                    .ifPresent(lending -> lending.changeGenre(audit.getSourceGenre()));
        }
        genreAuditRepo.deleteAll(audits);
    }

    @Transactional(readOnly = true)
    public List<ReaderLending> findByReaderAndIsbn(String readerNumber, String isbn, Boolean returned) {
        return lendingRepo.findByReaderAndIsbn(readerNumber, isbn).stream()
                .filter(lending -> returned == null || returned == lending.isReturned())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TopReader> findTop5() {
        return withReaders(lendingRepo.findTopReaders(TOP_5));
    }

    @Transactional(readOnly = true)
    public List<TopReader> findTop5ByGenre(String genre, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        return withReaders(lendingRepo.findTopReadersByGenre(genre, startDate, endDate, TOP_5));
    }

    private List<TopReader> withReaders(List<ReaderLendingCount> counts) {
        return counts.stream()
                .map(count -> new TopReader(
                        readerRepo.findByReaderNumber(count.readerNumber()).orElseThrow(), count.lendingCount()))
                .toList();
    }

    public record TopReader(ReaderDetails reader, long lendingCount) {
    }
}
