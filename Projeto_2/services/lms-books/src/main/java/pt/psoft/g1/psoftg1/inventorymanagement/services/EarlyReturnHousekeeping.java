package pt.psoft.g1.psoftg1.inventorymanagement.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.EarlyReturnRepository;

import java.time.Duration;
import java.time.Instant;

/**
 * Deletes the early returns whose lending never arrives: the ones of a lending that a later one had already replaced.
 * They are kept as long as the processed events, after which a late delivery is no longer expected.
 */
@Component
public class EarlyReturnHousekeeping {

    private final EarlyReturnRepository earlyReturns;
    private final Duration retention;

    public EarlyReturnHousekeeping(EarlyReturnRepository earlyReturns,
            @Value("${outbox.retention.processed-events:30d}") Duration retention) {
        this.earlyReturns = earlyReturns;
        this.retention = retention;
    }

    @Scheduled(cron = "${outbox.retention.cron:0 30 3 * * *}")
    @Transactional
    public void purge() {
        earlyReturns.deleteReceivedBefore(Instant.now().minus(retention));
    }
}
