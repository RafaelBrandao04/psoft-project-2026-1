package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology shared by the Domain Events of all services (same names as lms-readers and the events catalogue).
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "lms.rabbitmq")
public class RabbitmqProperties {

    private String exchange = "lms.events";
    private String dlx = "lms.events.dlx";
    private Queues queues = new Queues();
    private RoutingKeys routingKeys = new RoutingKeys();

    @Data
    public static class Queues {
        /** Command side: replies of the RF1 Saga. */
        private String sagas = "lms.books.sagas.queue";
        /** Command side: RF3 requests and lending facts that change the state of a book copy. */
        private String inventory = "lms.books.inventory.queue";
        /** Query side: catalogue events that feed the read model (shared by all query replicas). */
        private String catalogProjection = "lms.books.query.catalog.queue";
        /** Query side: lendings and reader interests that feed the statistics and the suggestions. */
        private String activityProjection = "lms.books.query.activity.queue";
        /** Command side: requests of a catalogue snapshot from the query side. */
        private String catalogSnapshot = "lms.books.command.catalog.queue";
    }

    @Data
    public static class RoutingKeys {
        private String genreConsolidationRequested = "books.genre.consolidation.requested";
        private String genreConsolidationCancelled = "books.genre.consolidation.cancelled";
        private String genreConsolidated = "books.genre.consolidated";
        private String genreConsolidationReadersUpdated = "readers.genre.consolidation.updated";
        private String genreConsolidationReadersFailed = "readers.genre.consolidation.failed";
        // Catalogue events (published by the command side through the Outbox, consumed by the query side)
        private String bookCreated = "books.book.created";
        private String bookUpdated = "books.book.updated";
        private String authorCreated = "books.author.created";
        private String authorUpdated = "books.author.updated";
        private String bookCopyAdded = "books.bookcopy.added";
        private String bookCopyStatusChanged = "books.bookcopy.status.changed";
        private String catalogSnapshotRequested = "books.catalog.snapshot.requested";
        private String featureReleaseChanged = "books.feature.release.changed";
        // RF3 (Saga coordinated by lms-lendings): request and compensation in, reply out
        private String bookCopyLossReported = "lendings.bookcopy.loss.reported";
        private String bookCopyLossCancelled = "lendings.bookcopy.loss.cancelled";
        private String bookCopyMarkedLost = "books.bookcopy.marked.lost";
        private String bookCopyMarkLostFailed = "books.bookcopy.mark.lost.failed";
        // Lending facts: they move a copy between AVAILABLE and LENT and feed the statistics of the query side
        private String lendingCreated = "lendings.lending.created";
        private String lendingReturned = "lendings.lending.returned";
        // Statistics and suggestions of the query side: what the other services already had, and the readers
        private String librarySnapshotRequested = "books.library.snapshot.requested";
        private String lendingHistorySnapshot = "lendings.history.snapshot";
        private String readerRegistered = "readers.reader.registered";
        private String readerUpdated = "readers.reader.updated";
    }
}
