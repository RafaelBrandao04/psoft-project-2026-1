package pt.psoft.g1.psoftg1.configuration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagInvalidationListener;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What happens to an event on a real broker when it cannot be applied: without the database it stays in the queue and
 * is applied afterwards; a malformed one goes to the DLQ and does not stop the others. The invalidation of the feature
 * flags, which does not use the database, is never stopped.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:users_outage;MODE=PostgreSQL;"
        + "DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "lms.events.database-check-interval-ms=200",
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.simple.default-requeue-rejected=false",
        "spring.rabbitmq.listener.simple.retry.enabled=true",
        "spring.rabbitmq.listener.simple.retry.max-attempts=5",
        "spring.rabbitmq.listener.simple.retry.initial-interval=10ms" })
class EventConsumptionIT {

    private static final String QUEUE = "lms.authnusers.sagas.queue";
    private static final String DLQ = QUEUE + ".dlq";
    private static final AtomicBoolean DATABASE_DOWN = new AtomicBoolean();

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13.7-management");

    @DynamicPropertySource
    static void broker(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
    }

    /** Fails like the connection pool does when the database does not answer. */
    @TestConfiguration
    static class DatabaseSwitch {
        @Bean
        static BeanPostProcessor databaseThatCanBeSwitchedOff() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String name) {
                    return !(bean instanceof DataSource dataSource) ? bean : new DelegatingDataSource(dataSource) {
                        @Override
                        public Connection getConnection() throws SQLException {
                            if (DATABASE_DOWN.get()) {
                                throw new SQLTransientConnectionException("Connection is not available");
                            }
                            return super.getConnection();
                        }
                    };
                }
            };
        }
    }

    @Autowired
    private RabbitListenerEndpointRegistry registry;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private AmqpAdmin amqpAdmin;
    @Autowired
    private UserRepository users;

    @BeforeEach
    void consuming() {
        await("the replica consumes", this::isConsuming);
        amqpAdmin.purgeQueue(DLQ);
    }

    @AfterEach
    void databaseUp() {
        DATABASE_DOWN.set(false);
    }

    @Test
    void anEventWaitsInTheQueueWithoutTheDatabaseAndIsAppliedAfterwards() {
        saveAccount("outage@mail.com");
        DATABASE_DOWN.set(true);
        publish(readerLoansVerified("outage@mail.com"));

        await("the replica stops consuming the events", () -> registry.getListenerContainers().stream()
                .filter(MessageListenerContainer::isRunning).count() == 1);
        assertThat(registry.getListenerContainer(FeatureFlagInvalidationListener.LISTENER_ID).isRunning()).isTrue();
        await("the event is back in the queue", () -> messages(QUEUE) == 1);
        assertThat(messages(DLQ)).isZero();

        DATABASE_DOWN.set(false);
        await("the event is applied", () -> isDisabled("outage@mail.com"));
        await("the replica consumes again", this::isConsuming);
        assertThat(messages(DLQ)).isZero();
    }

    @Test
    void aMalformedEventGoesToTheDlqAndTheReplicaKeepsConsuming() {
        saveAccount("after@mail.com");
        publish("not json");
        publish(readerLoansVerified("after@mail.com"));

        await("the event is in the DLQ", () -> messages(DLQ) == 1);
        await("the next one is applied", () -> isDisabled("after@mail.com"));
        assertThat(isConsuming()).isTrue();
    }

    private void saveAccount(String username) {
        users.save(User.newUser(username, "StrongPass1!", "Ana Silva"));
    }

    private boolean isDisabled(String username) {
        return !users.findByUsername(username).orElseThrow().isEnabled();
    }

    private static String readerLoansVerified(String username) {
        return "{\"eventId\":\"" + UUID.randomUUID() + "\",\"eventType\":\"ReaderLoansVerified\",\"eventVersion\":1,"
                + "\"occurredAt\":\"2026-12-30T10:00:00Z\",\"producer\":\"lms-lendings\",\"payload\":{\"sagaId\":\""
                + UUID.randomUUID() + "\",\"readerNumber\":\"2026/901\",\"username\":\"" + username
                + "\",\"activeLoansCount\":0}}";
    }

    private void publish(String event) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        rabbitTemplate.send("", QUEUE, new Message(event.getBytes(StandardCharsets.UTF_8), properties));
    }

    private boolean isConsuming() {
        return registry.getListenerContainers().stream().allMatch(MessageListenerContainer::isRunning);
    }

    private long messages(String queue) {
        QueueInformation info = amqpAdmin.getQueueInfo(queue);
        return info == null ? -1 : info.getMessageCount();
    }

    private static void await(String what, BooleanSupplier condition) {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as(what).isLessThan(deadline);
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(ex);
            }
        }
    }
}
