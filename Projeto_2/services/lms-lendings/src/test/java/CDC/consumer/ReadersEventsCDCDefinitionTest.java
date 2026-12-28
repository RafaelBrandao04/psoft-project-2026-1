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
import pt.psoft.g1.psoftg1.lendingmanagement.messaging.LendingSagaEventsConsumer;
import pt.psoft.g1.psoftg1.lendingmanagement.services.BookCopyLossService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.ReaderClosureService;
import pt.psoft.g1.psoftg1.replicas.messaging.ReplicaEventsConsumer;
import pt.psoft.g1.psoftg1.replicas.services.ReplicaService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static CDC.consumer.MessageContracts.LMS_LENDINGS;
import static CDC.consumer.MessageContracts.LMS_READERS;
import static CDC.consumer.MessageContracts.envelope;
import static CDC.consumer.MessageContracts.envelopeWithOccurredAt;
import static CDC.consumer.MessageContracts.metadata;
import static CDC.consumer.MessageContracts.parser;
import static CDC.consumer.MessageContracts.passThroughProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Consumer-driven contract of lms-lendings with the reader events of lms-readers, which feed the local replica of
 * readers (who may borrow), and with its replies to the RF3 Saga. occurredAt orders the events of a reader. lms-readers verifies it against
 * ReadersMessageProviders. Running this test writes target/pacts/lms-lendings-lms-readers.json.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactConsumerTest
@PactTestFor(providerName = LMS_READERS, providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class ReadersEventsCDCDefinitionTest {

    static final String SAGA_ID = "9999cccc-8888-4777-8666-555544443333";
    static final String READER_NUMBER = "2026/4";
    static final String USERNAME = "reader4@mail.com";
    static final String OCCURRED_AT = "2026-12-22T09:30:00Z";

    private final ReplicaService replicaService = mock(ReplicaService.class);
    private final BookCopyLossService lossService = mock(BookCopyLossService.class);

    @Pact(consumer = LMS_LENDINGS)
    V4Pact readerRegistered(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderRegistered event")
                .withMetadata(metadata("readers.reader.registered"))
                .withContent(envelopeWithOccurredAt("ReaderRegistered", OCCURRED_AT, payload -> payload
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("username", USERNAME)
                        .stringType("fullName", "Ana Silva")
                        .stringType("membershipStatus", "ACTIVE")
                        .booleanType("blockedForLending", false)))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact readerUpdated(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderUpdated event")
                .withMetadata(metadata("readers.reader.updated"))
                .withContent(envelopeWithOccurredAt("ReaderUpdated", OCCURRED_AT, payload -> payload
                        .stringType("readerNumber", READER_NUMBER)
                        .stringType("username", USERNAME)
                        .stringType("fullName", "Ana Maria Silva")
                        .stringType("membershipStatus", "ACTIVE")
                        .booleanType("blockedForLending", false)))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "readerRegistered")
    void replicatesANewReader(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyReader(READER_NUMBER, USERNAME, "Ana Silva", "ACTIVE", false,
                Instant.parse(OCCURRED_AT));
    }

    @Test
    @PactTestFor(pactMethod = "readerUpdated")
    void replicatesAReaderChange(List<V4Interaction.AsynchronousMessage> messages) {
        receive(messages);

        verify(replicaService).applyReader(eq(READER_NUMBER), eq(USERNAME), anyString(), eq("ACTIVE"), anyBoolean(),
                eq(Instant.parse(OCCURRED_AT)));
    }

    /** occurredAt is required: it orders the block against the reader events that feed the replica. */
    @Pact(consumer = LMS_LENDINGS)
    V4Pact readerBlocked(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderBlocked event")
                .withMetadata(metadata("readers.reader.blocked"))
                .withContent(envelopeWithOccurredAt("ReaderBlocked", OCCURRED_AT, payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))))
                .toPact();
    }

    @Pact(consumer = LMS_LENDINGS)
    V4Pact readerBlockFailed(MessagePactBuilder builder) {
        return builder.expectsToReceive("a ReaderBlockFailed event")
                .withMetadata(metadata("readers.reader.block.failed"))
                .withContent(envelope("ReaderBlockFailed", payload -> payload
                        .uuid("sagaId", UUID.fromString(SAGA_ID))
                        .stringType("errorReason", "Reader not found: 2026/4")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "readerBlocked")
    void confirmsTheBlockedReader(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaReply(messages);
        verify(lossService).readerBlocked(UUID.fromString(SAGA_ID), Instant.parse(OCCURRED_AT));
    }

    @Test
    @PactTestFor(pactMethod = "readerBlockFailed")
    void failsTheSagaWhenTheReaderIsNotBlocked(List<V4Interaction.AsynchronousMessage> messages) {
        receiveSagaReply(messages);
        verify(lossService).participantFailed(UUID.fromString(SAGA_ID), "lms-readers", "Reader not found: 2026/4");
    }

    private void receiveSagaReply(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new LendingSagaEventsConsumer(passThroughProcessor(), parser(), mock(ReaderClosureService.class), lossService,
                replicaService, mock(OutboxWriter.class), new RabbitmqProperties())
                .onSagaMessage(messages.get(0).contentsAsString());
    }

    private void receive(List<V4Interaction.AsynchronousMessage> messages) {
        assertThat(messages).hasSize(1);
        new ReplicaEventsConsumer(passThroughProcessor(), parser(), replicaService)
                .onReaderMessage(messages.get(0).contentsAsString());
    }
}
