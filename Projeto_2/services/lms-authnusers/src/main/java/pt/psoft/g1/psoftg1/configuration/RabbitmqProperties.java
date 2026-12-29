package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Externalized RabbitMQ topology configuration for lms-authnusers.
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
        private String sagas = "lms.authnusers.sagas.queue";
    }

    @Data
    public static class RoutingKeys {
        private String userUpdated = "users.user.updated";
        private String readerLoansVerified = "lendings.reader.loans.verified";
        private String readerClosureCancelled = "readers.reader.closure.cancelled";
        private String userAccountDisabled = "users.account.disabled";
        private String userAccountDisableFailed = "users.account.disable.failed";
    }
}
