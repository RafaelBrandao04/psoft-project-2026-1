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
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Instant;
import java.util.List;

import static CDC.consumer.MessageContracts.LMS_AUTHNUSERS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelopeWithOccurredAt;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-readers with the UserUpdated event emitted by lms-authnusers.
 * Keeps the reader contact replica (username/email and fullName) synchronized without cross-service DB coupling.
 * lms-authnusers verifies this pact against UsersMessageProviders.
 * Running this test writes target/pacts/lms-readers-lms-authnusers.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_AUTHNUSERS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class UsersEventsCDCDefinitionTest {

    static final String OCCURRED_AT = "2026-12-22T09:30:00Z";

    private final ReaderService readerService = mock(ReaderService.class);

    @Pact(consumer = LMS_READERS)
    V4Pact userUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a UserUpdated event")
                .withMetadata(metadata("users.user.updated"))
                .withContent(envelopeWithOccurredAt("UserUpdated", OCCURRED_AT, payload -> payload
                        .stringType("username", "reader4@mail.com")
                        .stringType("previousUsername", "reader4.old@mail.com")
                        .stringType("fullName", "Ana Maria Silva")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "userUpdated")
    void synchronizesReaderIdentityFromUserUpdatedEvent(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new ReaderDomainEventsConsumer(readerService, passThroughProcessor(), parser(), mock(OutboxWriter.class),
                new RabbitmqProperties())
                .onUserEventMessage(messages.get(0).contentsAsString());

        verify(readerService).syncUserIdentity("reader4@mail.com", "reader4.old@mail.com", "Ana Maria Silva",
                Instant.parse(OCCURRED_AT));
    }
}
