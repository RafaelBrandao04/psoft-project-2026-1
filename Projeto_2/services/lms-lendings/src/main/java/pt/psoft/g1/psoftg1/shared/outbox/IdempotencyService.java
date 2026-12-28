package pt.psoft.g1.psoftg1.shared.outbox;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Ensures at-least-once deliveries are processed at most once by checking and persisting
 * eventId in processed_events within the same local transaction (TM-04 / Saga Rule #8).
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);

    private final ProcessedEventRepository processedEventRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean tryClaimEvent(UUID eventId, String eventType, String consumerName) {
        if (eventId == null) {
            throw new IllegalArgumentException("eventId must not be null for idempotent processing");
        }
        if (processedEventRepository.existsById(eventId)) {
            log.info("[IDEMPOTENCY] Duplicate event '{}' ({}) ignored by consumer '{}'.",
                    eventId, eventType, consumerName);
            return false;
        }
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType, consumerName, Instant.now()));
            return true;
        } catch (DataIntegrityViolationException ex) {
            log.info("[IDEMPOTENCY] Concurrent duplicate event '{}' ({}) ignored by consumer '{}'.",
                    eventId, eventType, consumerName);
            return false;
        }
    }
}
