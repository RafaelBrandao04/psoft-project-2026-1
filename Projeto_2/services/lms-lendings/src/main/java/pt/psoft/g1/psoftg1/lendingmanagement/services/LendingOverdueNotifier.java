package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically publishes LendingOverdue for lendings that passed their limit date (lms-readers notifies the reader).
 * Disabled with lending.overdue.notifier.enabled=false (tests).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lending.overdue.notifier.enabled", havingValue = "true", matchIfMissing = true)
public class LendingOverdueNotifier {

    private static final Logger log = LoggerFactory.getLogger(LendingOverdueNotifier.class);

    private final LendingService lendingService;

    @Value("${lending.overdue.notifier.batch-size:200}")
    private int batchSize;

    @Scheduled(initialDelayString = "${lending.overdue.notifier.initial-delay-ms:60000}",
            fixedDelayString = "${lending.overdue.notifier.interval-ms:3600000}")
    public void notifyOverdue() {
        try {
            int notified;
            do {
                notified = lendingService.notifyOverdueLendings(batchSize);
                if (notified > 0) {
                    log.info("Published LendingOverdue for {} lending(s)", notified);
                }
            } while (notified == batchSize);
        } catch (OptimisticLockingFailureException otherReplica) {
            log.debug("Another replica notified the same overdue lendings: {}", otherReplica.getMessage());
        }
    }
}
