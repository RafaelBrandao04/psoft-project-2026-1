package pt.psoft.g1.psoftg1.catalogquery.projection;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.TestData;
import pt.psoft.g1.psoftg1.shared.events.CatalogEvents;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** An event that fails because MongoDB is down returns to the queue, and the failure is reported. */
class CatalogProjectionConsumerTest {

    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json().build();
    private final CatalogProjection projection = mock(CatalogProjection.class);
    private final ReadModelBootstrap bootstrap = mock(ReadModelBootstrap.class);
    private final CatalogProjectionConsumer consumer = new CatalogProjectionConsumer(
            new DomainEventParser(objectMapper), objectMapper, projection, bootstrap);

    @Test
    void aMongoFailureReturnsTheEventToTheQueueAndIsReported() throws Exception {
        when(projection.applyAuthor(any())).thenThrow(new DataAccessResourceFailureException("MongoDB down"));

        assertThatThrownBy(() -> consumer.onCatalogEventMessage(authorCreated()))
                .isInstanceOf(ImmediateRequeueAmqpException.class)
                .hasCauseInstanceOf(DataAccessResourceFailureException.class);
        verify(bootstrap).markFailure();
    }

    @Test
    void aMalformedEventIsNotAReadModelFailure() {
        Message message = new Message("{\"eventType\":\"AuthorCreated\",\"payload\":{\"authorNumber\":\"x\"}}"
                .getBytes(StandardCharsets.UTF_8), new MessageProperties());

        assertThatThrownBy(() -> consumer.onCatalogEventMessage(message)).isInstanceOf(IllegalArgumentException.class);
        verify(bootstrap, never()).markFailure();
    }

    private Message authorCreated() throws Exception {
        var payload = objectMapper.readTree("{\"authorNumber\":1,\"name\":\"Ana Pereira\",\"bio\":\"Bio\",\"version\":0}");
        var envelope = TestData.event(CatalogEvents.AUTHOR_CREATED, "lms-books", null, payload);
        return new Message(objectMapper.writeValueAsBytes(envelope), new MessageProperties());
    }
}
