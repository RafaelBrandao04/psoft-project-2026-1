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
import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-authnusers with the RF2 fan-out event emitted by lms-lendings once a reader is
 * verified to have zero active loans. lms-lendings verifies this pact against LendingsProducerFromPactBrokerCDCIT.
 * Running this test writes target/pacts/lms-authnusers-lms-lendings.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_LENDINGS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class LendingsSagaEventsCDCDefinitionTest {

    static final String SAGA_ID = "f9e8d7c6-b5a4-4321-9876-543210fedcba";
    static final String READER_NUMBER = "2026/4";
    static final String USERNAME = "reader4@mail.com";

    private final UserService userService = mock(UserService.class);
    private final OutboxWriter outboxWriter = mock(OutboxWriter.class);

    @Pact(consumer = LMS_AUTHNUSERS)
    V4Pact readerLoansVerified(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderLoansVerified event")
                .withMetadata(metadata("lendings.reader.loans.verified"))
                .withContent(envelope("ReaderLoansVerified", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("username", USERNAME)))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "readerLoansVerified")
    void disablesUserAccountAndEnqueuesConfirmation(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new UserSagaEventConsumer(userService, passThroughProcessor(), parser(), outboxWriter,
                new RabbitmqProperties())
                .onSagaEventMessage(messages.get(0).contentsAsString());

        verify(userService).disableAccountByUsername(USERNAME, UUID.fromString(SAGA_ID));
        verify(outboxWriter).enqueue(
                eq("User"),
                eq(USERNAME),
                eq("UserAccountDisabled"),
                eq("users.account.disabled"),
                eq(UUID.fromString(SAGA_ID)),
                any());
    }
}
