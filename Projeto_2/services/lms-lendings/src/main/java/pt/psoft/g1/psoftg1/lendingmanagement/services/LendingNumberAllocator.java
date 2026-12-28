package pt.psoft.g1.psoftg1.lendingmanagement.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumber;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingNumberSequence;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingNumberSequenceRepository;

/**
 * Hands out lending numbers inside the caller's transaction. The sequence row of the year is locked (SELECT ... FOR
 * UPDATE), so replicas sharing the database never repeat a number; the lock is held until the lending commits, which is
 * short. The rows of the current and of the next year are created at startup ({@link LendingNumberSequenceInitializer}),
 * so the insert below only runs when the service was not restarted across a new year.
 */
@Component
public class LendingNumberAllocator {

    private final LendingNumberSequenceRepository repository;
    private final int firstSequentialOffset;

    public LendingNumberAllocator(LendingNumberSequenceRepository repository,
            @Value("${lending.numbers.first-sequential-offset:0}") int firstSequentialOffset) {
        this.repository = repository;
        this.firstSequentialOffset = firstSequentialOffset;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public LendingNumber next(int year) {
        LendingNumberSequence sequence = repository.findForUpdate(year)
                .orElseGet(() -> repository.saveAndFlush(newSequence(year)));
        return sequence.next();
    }

    LendingNumberSequence newSequence(int year) {
        return new LendingNumberSequence(year, firstSequentialOffset);
    }

    /** Creates the row of the year when missing; false when it already existed. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean ensureSequence(int year) {
        if (repository.existsById(year)) {
            return false;
        }
        repository.saveAndFlush(newSequence(year));
        return true;
    }
}
