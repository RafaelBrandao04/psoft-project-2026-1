package pt.psoft.g1.psoftg1.readermanagement.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Instant;

/**
 * Republishes every reader as ReaderUpdated when the service starts, and when the query side of lms-books asks for the
 * readers because its database is empty (suggestions by interests). lms-lendings only knows the readers whose events
 * it received: the ones registered before its queue existed were unknown to it, and their lendings refused with 404.
 *
 * <p>The events carry the oldest possible date, so they only fill in readers that the consumer does not have. Any real
 * event is newer and wins, whatever the order of arrival, which makes repeating the snapshot harmless.
 */
@Service
public class ReaderSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(ReaderSnapshotService.class);
    static final Instant OLDER_THAN_ANY_EVENT = Instant.EPOCH;

    private final ReaderRepository readerRepository;
    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;
    private final TransactionTemplate transactionTemplate;
    private final int pageSize;

    public ReaderSnapshotService(ReaderRepository readerRepository, OutboxWriter outboxWriter,
            RabbitmqProperties rabbitmqProperties, TransactionTemplate transactionTemplate,
            @Value("${lms.readers.snapshot.page-size:100}") int pageSize) {
        this.readerRepository = readerRepository;
        this.outboxWriter = outboxWriter;
        this.rabbitmqProperties = rabbitmqProperties;
        this.transactionTemplate = transactionTemplate;
        this.pageSize = pageSize;
    }

    /** A failure here must not stop the service: the next start repeats the snapshot. */
    @EventListener(ApplicationReadyEvent.class)
    public void publishOnStart() {
        try {
            log.info("[READERS] Snapshot of {} reader(s) written to the outbox", republishAll());
        } catch (RuntimeException ex) {
            log.warn("[READERS] The snapshot of the readers failed: {}", ex.getMessage());
        }
    }

    /** One transaction per page. A reader registered meanwhile publishes its own event. */
    public int republishAll() {
        int published = 0;
        boolean more = true;
        for (int number = 0; more; number++) {
            PageRequest request = PageRequest.of(number, pageSize, Sort.by("id"));
            Page<ReaderDetails> page = transactionTemplate.execute(status -> {
                Page<ReaderDetails> readers = readerRepository.findAll(request);
                readers.forEach(this::enqueue);
                return readers;
            });
            published += page == null ? 0 : page.getNumberOfElements();
            more = page != null && page.hasNext();
        }
        return published;
    }

    private void enqueue(ReaderDetails reader) {
        outboxWriter.enqueue("Reader", reader.getReaderNumber(), ReaderClosureSagaService.READER_UPDATED,
                rabbitmqProperties.getRoutingKeys().getReaderUpdated(), null,
                ReaderServiceImpl.buildReaderProjectionPayload(reader), OLDER_THAN_ANY_EVENT);
    }
}
