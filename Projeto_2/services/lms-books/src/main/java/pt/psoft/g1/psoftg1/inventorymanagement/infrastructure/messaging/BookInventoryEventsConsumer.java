package pt.psoft.g1.psoftg1.inventorymanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.inventorymanagement.services.BookCopyService;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Consumes the events of lms-lendings that change a book copy: the RF3 Saga request and compensation, and the start
 * and end of a lending. Each event is claimed in processed_events in the same local transaction as its effect.
 */
@Component
@RequiredArgsConstructor
public class BookInventoryEventsConsumer {

    private static final Logger log = LoggerFactory.getLogger(BookInventoryEventsConsumer.class);

    static final String CONSUMER_NAME = "lms-books.inventory";
    static final String LOSS_REPORTED = "BookCopyLossReported";
    static final String LOSS_CANCELLED = "BookCopyLossCancelled";
    static final String LENDING_CREATED = "LendingCreated";
    static final String LENDING_RETURNED = "LendingReturned";

    private final DomainEventParser eventParser;
    private final IdempotentEventProcessor eventProcessor;
    private final BookCopyService copyService;
    private final CatalogEventPublisher eventPublisher;

    @RabbitListener(queues = "${lms.rabbitmq.queues.inventory:lms.books.inventory.queue}")
    public void onInventoryEventMessage(Message message) {
        handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
    }

    /** Returns false when the event was a duplicate and therefore had no effect. */
    public boolean handle(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        String copyId = DomainEventParser.text(payload, "copyId");
        String lendingNumber = DomainEventParser.text(payload, "lendingNumber");
        switch (envelope.getEventType()) {
            case LOSS_REPORTED -> {
                UUID sagaId = eventParser.sagaIdOf(envelope);
                String isbn = DomainEventParser.text(payload, "isbn");
                requireCopyId(copyId, envelope);
                // A business rejection rolls back and is answered with BookCopyMarkLostFailed (Saga rule #7).
                return eventProcessor.process(envelope, CONSUMER_NAME,
                        () -> copyService.markLost(sagaId, isbn, copyId, blankToNull(lendingNumber)),
                        rejection -> eventPublisher.copyMarkLostFailed(sagaId, isbn, copyId, rejection.getMessage()));
            }
            case LOSS_CANCELLED -> {
                UUID sagaId = eventParser.sagaIdOf(envelope);
                requireCopyId(copyId, envelope);
                return eventProcessor.process(envelope, CONSUMER_NAME, () -> copyService.revertLoss(sagaId, copyId));
            }
            case LENDING_CREATED, LENDING_RETURNED -> {
                if (copyId.isBlank()) {
                    // copyId is optional in the lending events (Tolerant Reader): without it no copy changes here.
                    log.debug("[BOOKS] {} {} has no copyId: inventory unchanged", envelope.getEventType(),
                            lendingNumber);
                    return false;
                }
                return eventProcessor.process(envelope, CONSUMER_NAME, () -> {
                    if (LENDING_CREATED.equals(envelope.getEventType())) {
                        copyService.lend(copyId, lendingNumber, envelope.getOccurredAt());
                    } else {
                        copyService.giveBack(copyId, lendingNumber);
                    }
                });
            }
            default -> {
                log.info("[BOOKS] Event type '{}' is not handled by {}", envelope.getEventType(), CONSUMER_NAME);
                return false;
            }
        }
    }

    private static void requireCopyId(String copyId, DomainEventEnvelope<JsonNode> envelope) {
        if (copyId.isBlank()) {
            throw new IllegalArgumentException(envelope.getEventType() + " " + envelope.getEventId()
                    + " has no copyId");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
