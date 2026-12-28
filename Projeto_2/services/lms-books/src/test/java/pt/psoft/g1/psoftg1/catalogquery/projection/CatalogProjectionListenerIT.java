package pt.psoft.g1.psoftg1.catalogquery.projection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

/**
 * What happens to an event the projection cannot apply, on a real broker: with MongoDB unreachable it stays in the
 * queue and the replica stops consuming until the next successful check; a malformed event goes to the DLQ.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = { "lms.read-model.check-interval=PT1H",
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.simple.default-requeue-rejected=false",
        "spring.rabbitmq.listener.simple.retry.enabled=true" })
@ActiveProfiles("query")
class CatalogProjectionListenerIT {

    private static final String QUEUE = "lms.books.query.catalog.queue";
    private static final String DLQ = QUEUE + ".dlq";

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0.14");
    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13.7-management");

    @DynamicPropertySource
    static void containers(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("books_query"));
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
    }

    @SpyBean
    private CatalogProjection projection;
    @Autowired
    private ReadModelBootstrap readModelBootstrap;
    @Autowired
    private RabbitListenerEndpointRegistry registry;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private AmqpAdmin amqpAdmin;
    @Autowired
    private MongoTemplate mongo;

    @BeforeEach
    void consuming() {
        readModelBootstrap.checkReadModel();
        await("the replica consumes", this::isConsuming);
        amqpAdmin.purgeQueue(QUEUE);
        amqpAdmin.purgeQueue(DLQ);
    }

    @Test
    void anEventWaitsInTheQueueWhileMongoIsUnreachableAndIsAppliedAfterwards() {
        doThrow(new DataAccessResourceFailureException("MongoDB down")).when(projection).applyAuthor(any());

        publish("{\"authorNumber\":7,\"name\":\"Ana Pereira\",\"bio\":\"Bio\",\"version\":0}");
        await("the replica stops consuming", () -> !isConsuming());
        await("the event is back in the queue", () -> messages(QUEUE) == 1);
        assertThat(messages(DLQ)).isZero();

        reset(projection);
        await("the replica consumes again", () -> {
            readModelBootstrap.checkReadModel();
            return isConsuming();
        });
        await("the event is applied", () -> mongo.count(authorNamed("Ana Pereira"), AuthorDocument.class) == 1);
        assertThat(messages(DLQ)).isZero();
    }

    @Test
    void aMalformedEventGoesToTheDlqAndTheReplicaKeepsConsuming() {
        publish("{\"authorNumber\":\"not a number\"}");

        await("the event is in the DLQ", () -> messages(DLQ) == 1);
        assertThat(messages(QUEUE)).isZero();
        assertThat(isConsuming()).isTrue();
    }

    private void publish(String payload) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        String event = "{\"eventId\":\"" + UUID.randomUUID() + "\",\"eventType\":\"AuthorCreated\","
                + "\"eventVersion\":1,\"occurredAt\":\"2026-12-28T10:00:00Z\",\"producer\":\"lms-books\",\"payload\":"
                + payload + "}";
        rabbitTemplate.send("", QUEUE, new Message(event.getBytes(StandardCharsets.UTF_8), properties));
    }

    private boolean isConsuming() {
        return registry.getListenerContainer(CatalogProjectionListener.ID).isRunning();
    }

    private long messages(String queue) {
        QueueInformation info = amqpAdmin.getQueueInfo(queue);
        return info == null ? -1 : info.getMessageCount();
    }

    private static Query authorNamed(String name) {
        return Query.query(Criteria.where("name").is(name));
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
