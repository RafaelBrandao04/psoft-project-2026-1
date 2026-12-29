package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology of lms-lendings, with the names the other services already use (events catalogue).
 * Each routing key is bound to a single queue of this service: processed_events is keyed by eventId, so the same
 * event delivered to two queues of the same service would be claimed by the first one only.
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
        /** Books and copies replicated from lms-books (local CQRS projection). */
        private String catalog = "lms.lendings.catalog.queue";
        /** Readers replicated from lms-readers. */
        private String readers = "lms.lendings.readers.queue";
        /** Saga steps: RF2 requests and RF3 replies. */
        private String sagas = "lms.lendings.sagas.queue";
        /** Requests of the lending history, for the statistics of lms-books-query. */
        private String snapshots = "lms.lendings.snapshots.queue";
    }

    @Data
    public static class RoutingKeys {
        // Published by lms-lendings
        private String lendingCreated = "lendings.lending.created";
        private String lendingRenewed = "lendings.lending.renewed";
        private String lendingReturned = "lendings.lending.returned";
        private String lendingOverdue = "lendings.lending.overdue";
        private String readerLoansVerified = "lendings.reader.loans.verified";
        private String readerHasActiveLoans = "lendings.reader.has.active.loans";
        private String bookCopyLossReported = "lendings.bookcopy.loss.reported";
        private String bookCopyLossCancelled = "lendings.bookcopy.loss.cancelled";
        private String lendingHistorySnapshot = "lendings.history.snapshot";

        // Consumed from lms-books
        private String bookCreated = "books.book.created";
        private String bookUpdated = "books.book.updated";
        private String bookCopyAdded = "books.bookcopy.added";
        private String bookCopyStatusChanged = "books.bookcopy.status.changed";

        private String bookCopyMarkedLost = "books.bookcopy.marked.lost";
        private String bookCopyMarkLostFailed = "books.bookcopy.mark.lost.failed";
        private String librarySnapshotRequested = "books.library.snapshot.requested";

        // Consumed from lms-readers
        private String readerRegistered = "readers.reader.registered";
        private String readerUpdated = "readers.reader.updated";
        private String readerClosureRequested = "readers.reader.closure.requested";
        private String readerMembershipClosed = "readers.reader.membership.closed";
        private String readerClosureCancelled = "readers.reader.closure.cancelled";
        private String readerBlocked = "readers.reader.blocked";
        private String readerBlockFailed = "readers.reader.block.failed";
    }
}
