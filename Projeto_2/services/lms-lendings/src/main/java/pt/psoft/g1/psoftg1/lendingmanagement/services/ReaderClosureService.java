package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.util.UUID;

/**
 * Participant of lms-lendings in the RF2 Saga (close a reader's membership, Student B). lms-lendings owns the answer
 * to "does the reader have active loans?" and, when the answer is no, holds new lendings of the reader until the Saga
 * ends, so the answer stays true until the membership is closed. Runs in the consumer's transaction.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ReaderClosureService {

    private final ReaderReplicaRepository readerRepository;
    private final LendingRepository lendingRepository;

    /** Answer of the verification step. reason is set when verified is false. */
    public record LoansVerification(boolean verified, int activeLoansCount, String reason) {
    }

    public LoansVerification verifyNoActiveLoans(UUID sagaId, String readerNumber) {
        ReaderReplica reader = lockOrCreate(readerNumber);
        int active = lendingRepository.findActiveByReaderNumber(readerNumber).size();
        if (active > 0) {
            return new LoansVerification(false, active, "Reader " + readerNumber + " has " + active
                    + " active lending(s)");
        }
        if (!reader.holdForClosure(sagaId)) {
            return new LoansVerification(false, 0, "Reader " + readerNumber
                    + " is already being closed by another request");
        }
        readerRepository.save(reader);
        return new LoansVerification(true, 0, null);
    }

    public void membershipClosed(UUID sagaId, String readerNumber) {
        ReaderReplica reader = lockOrCreate(readerNumber);
        reader.closeMembership(sagaId);
        readerRepository.save(reader);
    }

    /** Compensation: releases the hold only if this Saga placed it. */
    public boolean closureCancelled(UUID sagaId, String readerNumber) {
        return readerRepository.findForUpdate(requireReader(readerNumber))
                .map(reader -> {
                    boolean released = reader.releaseClosure(sagaId);
                    if (released) {
                        readerRepository.save(reader);
                    }
                    return released;
                })
                .orElse(false);
    }

    /**
     * The replica may not exist yet when the reader event is still on its way: a reader unknown here has no lending
     * here, and the hold must still be placed, so the row is created and the reader event fills it in later.
     */
    private ReaderReplica lockOrCreate(String readerNumber) {
        return readerRepository.findForUpdate(requireReader(readerNumber))
                .orElseGet(() -> readerRepository.saveAndFlush(new ReaderReplica(readerNumber)));
    }

    private static String requireReader(String readerNumber) {
        if (readerNumber == null || readerNumber.isBlank()) {
            throw new IllegalArgumentException("readerNumber is required");
        }
        return readerNumber;
    }
}
