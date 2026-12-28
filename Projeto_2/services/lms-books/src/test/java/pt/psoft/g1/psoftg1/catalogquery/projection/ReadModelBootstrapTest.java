package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.MutableClock;
import pt.psoft.g1.psoftg1.catalogquery.model.AuthorDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.BookDocument;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelIndexes;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * When the read model is rebuilt from the command side: empty at start or while it stays empty (at most once per
 * retry window), and once after a MongoDB failure, even if MongoDB came back with its data (it may lack the last
 * writes). The replica consumes events only while MongoDB answers.
 */
class ReadModelBootstrapTest {

    private static final Duration EMPTY_RETRY = Duration.ofMinutes(1);

    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final ReadModelIndexes indexes = mock(ReadModelIndexes.class);
    private final CatalogProjectionListener listener = mock(CatalogProjectionListener.class);
    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json().build();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-27T10:00:00Z"));
    private ReadModelBootstrap bootstrap;

    @BeforeEach
    void setUp() {
        bootstrap = new ReadModelBootstrap(mongo, rabbitTemplate, new RabbitmqProperties(), objectMapper, indexes,
                listener, EMPTY_RETRY, clock);
    }

    @Test
    void anEmptyReadModelAsksAtStartAndThenAtMostOncePerRetryWindow() {
        readModel(0);

        bootstrap.requestSnapshotIfEmpty();
        assertThat(requests(1)).contains("\"reason\":\"EMPTY_READ_MODEL\"", "\"producer\":\"lms-books-query\"");

        clock.advance(Duration.ofSeconds(10));
        bootstrap.checkReadModel();
        clock.advance(Duration.ofSeconds(49));
        bootstrap.checkReadModel();
        requests(1);

        clock.advance(Duration.ofSeconds(1));
        bootstrap.checkReadModel();
        requests(2);
        verify(indexes, times(2)).ensureIndexes();
    }

    @Test
    void aReadModelWithDataIsLeftAlone() {
        readModel(3);

        bootstrap.requestSnapshotIfEmpty();
        bootstrap.checkReadModel();

        verify(rabbitTemplate, never()).send(any(), any(), any(Message.class));
        verify(indexes, never()).ensureIndexes();
        verify(listener, times(2)).resume();
    }

    @Test
    void theEventsAreConsumedOnlyWhileMongoAnswersAndAfterTheIndexesExist() {
        when(mongo.estimatedCount(BookDocument.class)).thenThrow(new DataAccessResourceFailureException("down"));
        bootstrap.requestSnapshotIfEmpty();
        verify(listener).pause();
        verify(listener, never()).resume();

        readModel(3);
        bootstrap.checkReadModel();
        InOrder order = inOrder(indexes, listener);
        order.verify(indexes).ensureIndexes();
        order.verify(listener).resume();
    }

    @Test
    void aFailedCheckAsksForOneSnapshotWhenMongoIsBackWithItsData() {
        when(mongo.estimatedCount(BookDocument.class)).thenThrow(new DataAccessResourceFailureException("down"));
        bootstrap.checkReadModel();
        assertThat(bootstrap.failedSinceLastRequest()).isTrue();
        verify(rabbitTemplate, never()).send(any(), any(), any(Message.class));

        readModel(3);
        bootstrap.checkReadModel();
        assertThat(requests(1)).contains("\"reason\":\"READ_MODEL_RECOVERED\"");
        verify(indexes).ensureIndexes();
        assertThat(bootstrap.failedSinceLastRequest()).isFalse();

        bootstrap.checkReadModel();
        requests(1);
    }

    @Test
    void aFailureReportedByTheProjectionIsRecoveredByTheNextCheck() {
        readModel(3);

        bootstrap.markFailure();
        bootstrap.checkReadModel();

        assertThat(requests(1)).contains("\"reason\":\"READ_MODEL_RECOVERED\"");
    }

    @Test
    void aRequestThatCannotBeSentIsAskedAgainByTheNextCheck() {
        readModel(3);
        doThrow(new AmqpConnectException(new ConnectException("broker down")))
                .doNothing()
                .when(rabbitTemplate).send(eq("lms.events"), eq("books.catalog.snapshot.requested"), any(Message.class));

        bootstrap.markFailure();
        bootstrap.checkReadModel();
        assertThat(bootstrap.failedSinceLastRequest()).isTrue();

        bootstrap.checkReadModel();
        assertThat(bootstrap.failedSinceLastRequest()).isFalse();
        verify(rabbitTemplate, times(2)).send(eq("lms.events"), eq("books.catalog.snapshot.requested"),
                any(Message.class));
    }

    private void readModel(long documents) {
        // doReturn: the count may be stubbed to throw before (MongoDB down)
        doReturn(documents).when(mongo).estimatedCount(BookDocument.class);
        doReturn(documents).when(mongo).estimatedCount(AuthorDocument.class);
    }

    /** Checks how many snapshot requests were sent and returns the body of the last one. */
    private String requests(int expected) {
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate, times(expected)).send(eq("lms.events"), eq("books.catalog.snapshot.requested"),
                sent.capture());
        return new String(sent.getValue().getBody(), StandardCharsets.UTF_8);
    }
}
