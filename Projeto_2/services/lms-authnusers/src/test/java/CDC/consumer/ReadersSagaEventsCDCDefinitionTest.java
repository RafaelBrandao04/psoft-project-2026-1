package CDC.consumer;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging.UserSagaEventConsumer;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

import java.util.List;
import java.util.UUID;

import static CDC.consumer.MessageContracts.LMS_AUTHNUSERS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-authnusers with the RF2 compensation event emitted by lms-readers when a reader
 * closure Saga is cancelled or times out. lms-readers will verify this pact once the RF2 initiator is implemented (#38).
 * Running this test writes target/pacts/lms-authnusers-lms-readers.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_READERS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class ReadersSagaEventsCDCDefinitionTest {

    static final String SAGA_ID = "f9e8d7c6-b5a4-4321-9876-543210fedcba";
    static final String USERNAME = "reader4@mail.com";

    private final UserService userService = mock(UserService.class);

    @Pact(consumer = LMS_AUTHNUSERS)
    V4Pact readerClosureCancelled(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderClosureCancelled event")
                .withMetadata(metadata("readers.reader.closure.cancelled"))
                .withContent(envelope("ReaderClosureCancelled", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("username", USERNAME)))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "readerClosureCancelled")
    void reactivatesUserAccountIfDisabledBySaga(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new UserSagaEventConsumer(userService, passThroughProcessor(), parser(), mock(OutboxWriter.class),
                new RabbitmqProperties())
                .onSagaEventMessage(messages.get(0).contentsAsString());

        verify(userService).reactivateAccountIfDisabledBySaga(USERNAME, UUID.fromString(SAGA_ID));
    }
}
