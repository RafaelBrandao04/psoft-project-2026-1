package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.mongodb.core.MongoTemplate;
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjectionListener;
import pt.psoft.g1.psoftg1.catalogquery.projection.ReadModelBootstrap;
import pt.psoft.g1.psoftg1.catalogquery.model.ReadModelIndexes;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.time.Duration;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * The messages lms-books-query publishes: the requests of what it is missing, to lms-books (the catalogue) and to
 * lms-lendings and lms-readers (lendings and interests), sent by the real {@link ReadModelBootstrap} when it finds the
 * read model empty and captured where they reach RabbitMQ (routing key and content type included).
 */
public class QueryMessageProviders {

    @PactVerifyProvider("a CatalogSnapshotRequested event")
    public MessageAndMetadata catalogSnapshotRequested() {
        return requestOfAnEmptyReadModel(new RabbitmqProperties().getRoutingKeys().getCatalogSnapshotRequested());
    }

    @PactVerifyProvider("a LibrarySnapshotRequested event")
    public MessageAndMetadata librarySnapshotRequested() {
        return requestOfAnEmptyReadModel(new RabbitmqProperties().getRoutingKeys().getLibrarySnapshotRequested());
    }

    private static MessageAndMetadata requestOfAnEmptyReadModel(String expectedKey) {
        MongoTemplate mongo = mock(MongoTemplate.class);
        doReturn(0L).when(mongo).estimatedCount(any(Class.class));
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new ReadModelBootstrap(mongo, rabbit, new RabbitmqProperties(), OutboxCapture.objectMapper(),
                mock(ReadModelIndexes.class), mock(CatalogProjectionListener.class), Duration.ofMinutes(1),
                Duration.ofMinutes(5)).requestSnapshotIfEmpty();

        ArgumentCaptor<Message> message = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(anyString(), eq(expectedKey), message.capture());
        return new MessageAndMetadata(message.getValue().getBody(),
                Map.of("contentType", message.getValue().getMessageProperties().getContentType(),
                        "routingKey", expectedKey));
    }
}
