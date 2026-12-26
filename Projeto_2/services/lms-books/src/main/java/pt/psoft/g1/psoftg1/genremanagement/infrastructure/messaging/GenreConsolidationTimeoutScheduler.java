package pt.psoft.g1.psoftg1.genremanagement.infrastructure.messaging;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;

/**
 * Timeout compensation of RF1: the service that waits (lms-books), not the broker, checks for Sagas without a reply.
 * Every replica runs it; the SKIP LOCKED query makes each overdue Saga be cancelled by a single replica.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lms.sagas.genre-consolidation.timeout-check-enabled", havingValue = "true",
        matchIfMissing = true)
public class GenreConsolidationTimeoutScheduler {

    private final GenreConsolidationService consolidationService;

    @Scheduled(fixedDelayString = "${lms.sagas.genre-consolidation.check-interval-ms:5000}",
            initialDelayString = "${lms.sagas.genre-consolidation.check-interval-ms:5000}")
    public void cancelOverdueSagas() {
        consolidationService.cancelOverdue(Instant.now());
    }
}
