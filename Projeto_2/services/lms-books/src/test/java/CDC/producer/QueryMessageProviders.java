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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * The message lms-books-query publishes: the snapshot request, sent by the real {@link ReadModelBootstrap} when it
 * finds the read model empty, captured where it reaches RabbitMQ (routing key and content type included).
 */
public class QueryMessageProviders {

    @PactVerifyProvider("a CatalogSnapshotRequested event")
    public MessageAndMetadata catalogSnapshotRequested() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        doReturn(0L).when(mongo).estimatedCount(any(Class.class));
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new ReadModelBootstrap(mongo, rabbit, new RabbitmqProperties(), OutboxCapture.objectMapper(),
                mock(ReadModelIndexes.class), mock(CatalogProjectionListener.class), Duration.ofMinutes(1)).requestSnapshotIfEmpty();

        ArgumentCaptor<String> routingKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Message> message = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(anyString(), routingKey.capture(), message.capture());
        return new MessageAndMetadata(message.getValue().getBody(),
                Map.of("contentType", message.getValue().getMessageProperties().getContentType(),
                        "routingKey", routingKey.getValue()));
    }
}
