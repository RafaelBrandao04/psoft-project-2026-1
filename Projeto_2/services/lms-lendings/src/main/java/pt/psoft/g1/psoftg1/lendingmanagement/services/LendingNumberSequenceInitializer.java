package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Creates the sequence rows of the current and of the next year at startup, so concurrent first lendings of a year in
 * several replicas only lock an existing row and never race to insert it. Two replicas starting together may both try
 * the insert: the loser gets a duplicate key, which only means the row is there.
 */
@Component
@RequiredArgsConstructor
public class LendingNumberSequenceInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LendingNumberSequenceInitializer.class);

    private final LendingNumberAllocator allocator;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        int year = LocalDate.now(clock).getYear();
        for (int y = year; y <= year + 1; y++) {
            try {
                if (allocator.ensureSequence(y)) {
                    log.info("Created lending number sequence for {}", y);
                }
            } catch (DataIntegrityViolationException alreadyCreated) {
                log.debug("Lending number sequence for {} created by another replica", y);
            }
        }
    }
}
