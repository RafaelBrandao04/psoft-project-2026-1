package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService;

import java.time.Instant;

/**
 * Timeout compensation of RF2: the service that waits (lms-readers), not the broker, checks for Sagas without
 * complete confirmation before the deadline (Saga Rule #6). Every replica runs it; SKIP LOCKED ensures each
 * overdue Saga is cancelled once.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lms.sagas.reader-closure.timeout-check-enabled", havingValue = "true",
        matchIfMissing = true)
public class ReaderClosureTimeoutScheduler {

    private final ReaderClosureSagaService readerClosureSagaService;

    @Scheduled(fixedDelayString = "${lms.sagas.reader-closure.check-interval-ms:5000}",
            initialDelayString = "${lms.sagas.reader-closure.check-interval-ms:5000}")
    public void cancelOverdueSagas() {
        readerClosureSagaService.cancelOverdue(Instant.now());
    }
}
