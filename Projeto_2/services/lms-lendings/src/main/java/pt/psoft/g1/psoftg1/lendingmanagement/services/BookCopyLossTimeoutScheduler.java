package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Timeout of RF3: the service that waits (lms-lendings), not the broker, looks for Sagas without a reply.
 * Disabled with lms.sagas.book-copy-loss.timeout-check-enabled=false (tests).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lms.sagas.book-copy-loss.timeout-check-enabled", havingValue = "true",
        matchIfMissing = true)
public class BookCopyLossTimeoutScheduler {

    private final BookCopyLossService lossService;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${lms.sagas.book-copy-loss.check-interval-ms:5000}",
            initialDelayString = "${lms.sagas.book-copy-loss.check-interval-ms:5000}")
    public void cancelOverdueSagas() {
        lossService.cancelOverdue(clock.instant());
    }
}
