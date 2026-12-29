package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Externalized RabbitMQ topology configuration for lms-readers.
 * The names in use are listed in domain-events-catalog.md, section 2.1 (the same in the four services).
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
        private String lendings = "lms.readers.lendings.queue";
        private String users = "lms.readers.users.queue";
        private String genres = "lms.readers.genres.queue";
        private String sagas = "lms.readers.sagas.queue";
        private String snapshots = "lms.readers.snapshots.queue";
    }

    @Data
    public static class RoutingKeys {
        private String readerRegistered = "readers.reader.registered";
        private String readerUpdated = "readers.reader.updated";
        private String lendingCreated = "lendings.lending.created";
        private String lendingRenewed = "lendings.lending.renewed";
        private String lendingReturned = "lendings.lending.returned";
        private String lendingOverdue = "lendings.lending.overdue";
        private String userUpdated = "users.user.updated";
        private String genreConsolidationRequested = "books.genre.consolidation.requested";
        private String genreConsolidationCancelled = "books.genre.consolidation.cancelled";
        private String genreConsolidationReadersUpdated = "readers.genre.consolidation.updated";
        private String genreConsolidationReadersFailed = "readers.genre.consolidation.failed";
        private String librarySnapshotRequested = "books.library.snapshot.requested";
        private String bookCopyLossReported = "lendings.bookcopy.loss.reported";
        private String bookCopyLossCancelled = "lendings.bookcopy.loss.cancelled";
        private String readerBlocked = "readers.reader.blocked";
        private String readerBlockFailed = "readers.reader.block.failed";
        private String readerClosureRequested = "readers.reader.closure.requested";
        private String readerMembershipClosed = "readers.reader.membership.closed";
        private String readerClosureCancelled = "readers.reader.closure.cancelled";
        private String readerLoansVerified = "lendings.reader.loans.verified";
        private String readerHasActiveLoans = "lendings.reader.has.active.loans";
        private String userAccountDisabled = "users.account.disabled";
        private String userAccountDisableFailed = "users.account.disable.failed";
    }
}
