package CDC.consumer;

import au.com.dius.pact.core.model.DefaultPactReader;
import au.com.dius.pact.core.model.Pact;
import au.com.dius.pact.core.model.messaging.Message;
import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjection;

import java.io.File;
import java.util.List;

import static CDC.consumer.CatalogEventContract.amqpMessage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mockingDetails;

/**
 * Replays every message of the pact file through the query side's listener, as a broker would deliver it. In the
 * pact-consumer-tests profile the file comes from the Pact Broker, so this checks the published version of the contract.
 */
class BooksCDCConsumerIT {

    private static final File PACT = new File("target/pacts/" + CatalogEventContract.CONSUMER + "-"
            + CatalogEventContract.PROVIDER + ".json");

    @Test
    void everyMessageOfThePactIsReadByTheQuerySide() {
        Pact pact = DefaultPactReader.INSTANCE.loadPact(PACT);
        List<Message> messages = pact.asMessagePact().get().getMessages();
        assertThat(messages).hasSize(7);

        for (Message message : messages) {
            CatalogProjection projection = CatalogEventContract.projection();
            assertDoesNotThrow(() -> CatalogEventContract.consumer(projection)
                    .onCatalogEventMessage(amqpMessage(message.contentsAsString())), message.getDescription());
            // exactly one change of the read model per event: the event type was recognised and its payload read
            assertThat(mockingDetails(projection).getInvocations().stream()
                    .filter(invocation -> invocation.getMethod().getName().startsWith("apply")))
                    .as(message.getDescription()).hasSize(1);
        }
    }
}
