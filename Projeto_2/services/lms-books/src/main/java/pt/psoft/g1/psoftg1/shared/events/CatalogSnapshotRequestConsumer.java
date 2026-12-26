package pt.psoft.g1.psoftg1.shared.events;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;

/**
 * A query replica started with an empty read model (new MongoDB, first start): the command side republishes the
 * catalogue through the Outbox. Repeated requests only republish again, which the read model ignores (versions).
 */
@Component
@RequiredArgsConstructor
public class CatalogSnapshotRequestConsumer {

    private static final Logger log = LoggerFactory.getLogger(CatalogSnapshotRequestConsumer.class);

    private final DomainEventParser eventParser;
    private final CatalogSnapshotService snapshotService;

    @RabbitListener(queues = "${lms.rabbitmq.queues.catalog-snapshot:lms.books.command.catalog.queue}")
    public void onSnapshotRequest(Message message) {
        handle(eventParser.parse(new String(message.getBody(), StandardCharsets.UTF_8)));
    }

    public boolean handle(DomainEventEnvelope<?> envelope) {
        if (!CatalogEvents.CATALOG_SNAPSHOT_REQUESTED.equals(envelope.getEventType())) {
            log.info("[BOOKS] Event type '{}' is not a snapshot request", envelope.getEventType());
            return false;
        }
        log.info("[BOOKS] Catalogue snapshot requested by {} ({})", envelope.getProducer(), envelope.getEventId());
        snapshotService.republishAll();
        return true;
    }
}
