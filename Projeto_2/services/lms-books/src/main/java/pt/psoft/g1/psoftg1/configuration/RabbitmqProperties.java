package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology shared by the Domain Events of all services (same names as lms-readers).
 * The legacy LMS.books direct exchange of the supplied code (RabbitmqClientConfig) is kept apart.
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
        private String sagas = "lms.books.sagas.queue";
    }

    @Data
    public static class RoutingKeys {
        private String genreConsolidationRequested = "books.genre.consolidation.requested";
        private String genreConsolidationCancelled = "books.genre.consolidation.cancelled";
        private String genreConsolidated = "books.genre.consolidated";
        private String genreConsolidationReadersUpdated = "readers.genre.consolidation.updated";
        private String genreConsolidationReadersFailed = "readers.genre.consolidation.failed";
    }
}
