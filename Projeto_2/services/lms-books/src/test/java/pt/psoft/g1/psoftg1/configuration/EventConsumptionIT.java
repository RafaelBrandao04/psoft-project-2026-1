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
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.BookCopyRepository;
import pt.psoft.g1.psoftg1.inventorymanagement.repositories.EarlyReturnRepository;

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
 * is applied afterwards; a malformed one goes to the DLQ and does not stop the others.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:books_outage",
        "lms.events.database-check-interval-ms=200",
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.simple.default-requeue-rejected=false",
        "spring.rabbitmq.listener.simple.retry.enabled=true",
        "spring.rabbitmq.listener.simple.retry.max-attempts=5",
        "spring.rabbitmq.listener.simple.retry.initial-interval=10ms" })
class EventConsumptionIT {

    private static final String QUEUE = "lms.books.inventory.queue";
    private static final String DLQ = QUEUE + ".dlq";
    private static final String ISBN = "9789720706386";
    private static final String COPY_ID = BookCopy.copyIdOf(ISBN, 1);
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
    private EarlyReturnRepository earlyReturns;
    @Autowired
    private BookCopyRepository copies;

    @BeforeEach
    void consuming() {
        await("the replica consumes", this::isConsuming);
        amqpAdmin.purgeQueue(DLQ);
        if (copies.findByCopyId(COPY_ID).isEmpty()) {
            copies.save(new BookCopy(ISBN, 1));
        }
    }

    @AfterEach
    void databaseUp() {
        DATABASE_DOWN.set(false);
    }

    @Test
    void anEventWaitsInTheQueueWithoutTheDatabaseAndIsAppliedAfterwards() {
        DATABASE_DOWN.set(true);
        publish(lendingReturned("2026/901"));

        await("the replica stops consuming", () -> registry.getListenerContainers().stream()
                .noneMatch(MessageListenerContainer::isRunning));
        await("the event is back in the queue", () -> messages(QUEUE) == 1);
        assertThat(messages(DLQ)).isZero();

        DATABASE_DOWN.set(false);
        await("the event is applied", () -> earlyReturns.existsById("2026/901"));
        await("the replica consumes again", this::isConsuming);
        assertThat(messages(DLQ)).isZero();
    }

    @Test
    void aMalformedEventGoesToTheDlqAndTheReplicaKeepsConsuming() {
        publish("not json");
        publish(lendingReturned("2026/902"));

        await("the event is in the DLQ", () -> messages(DLQ) == 1);
        await("the next one is applied", () -> earlyReturns.existsById("2026/902"));
        assertThat(isConsuming()).isTrue();
    }

    /** The return of a lending this service has not seen: it is stored, which shows that the event was applied. */
    private static String lendingReturned(String lendingNumber) {
        return "{\"eventId\":\"" + UUID.randomUUID() + "\",\"eventType\":\"LendingReturned\",\"eventVersion\":1,"
                + "\"occurredAt\":\"2026-12-30T10:00:00Z\",\"producer\":\"lms-lendings\",\"payload\":{\"lendingNumber\":\""
                + lendingNumber + "\",\"copyId\":\"" + COPY_ID + "\"}}";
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
