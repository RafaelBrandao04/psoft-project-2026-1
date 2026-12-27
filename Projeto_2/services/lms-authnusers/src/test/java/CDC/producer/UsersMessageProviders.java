package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.shared.repositories.ForbiddenNameRepository;
import pt.psoft.g1.psoftg1.usermanagement.infrastructure.messaging.UserSagaEventConsumer;
import pt.psoft.g1.psoftg1.usermanagement.model.Reader;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;
import pt.psoft.g1.psoftg1.usermanagement.services.EditUserMapper;
import pt.psoft.g1.psoftg1.usermanagement.services.UpdateOwnAccountRequest;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Every domain/Saga message lms-authnusers publishes, indexed by the shared CDC interaction description
 * "a(n) <eventType> event". Each method invokes the real service or consumer that writes into the Outbox.
 */
public class UsersMessageProviders {

    private static final UUID RF2_SAGA_ID = UUID.fromString("f9e8d7c6-b5a4-4321-9876-543210fedcba");

    // Identity synchronization event for lms-readers

    @PactVerifyProvider("a UserUpdated event")
    public MessageAndMetadata userUpdated() {
        return OutboxCapture.single(writer -> {
            UserRepository userRepo = mock(UserRepository.class);
            ForbiddenNameRepository forbiddenRepo = mock(ForbiddenNameRepository.class);
            Reader existing = Reader.newReader("reader4.old@mail.com", "Reader1!", "Ana Silva");
            when(userRepo.findById(42L)).thenReturn(Optional.of(existing));
            when(userRepo.findByUsername("reader4@mail.com")).thenReturn(Optional.empty());
            when(forbiddenRepo.findByForbiddenNameIsContained(anyString())).thenReturn(List.of());
            when(userRepo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

            UpdateOwnAccountRequest req = new UpdateOwnAccountRequest();
            req.setUsername("reader4@mail.com");
            req.setName("Ana Maria Silva");

            new UserService(userRepo, mock(EditUserMapper.class), forbiddenRepo, writer, new RabbitmqProperties())
                    .updateOwnAccount(42L, req);
        });
    }

    // RF2 Saga replies to lms-readers

    @PactVerifyProvider("a UserAccountDisabled event")
    public MessageAndMetadata userAccountDisabled() {
        return OutboxCapture.single(writer -> {
            UserService userService = mock(UserService.class);
            consumer(userService, writer).onSagaEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"ReaderLoansVerified\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"readerNumber\":\"2026/4\",\"username\":\"reader4@mail.com\"}}",
                    UUID.randomUUID(), RF2_SAGA_ID));
        });
    }

    @PactVerifyProvider("a UserAccountDisableFailed event")
    public MessageAndMetadata userAccountDisableFailed() {
        return OutboxCapture.single(writer -> {
            UserService userService = mock(UserService.class);
            doThrow(new NotFoundException(User.class, "missing@mail.com"))
                    .when(userService).disableAccountByUsername("missing@mail.com", RF2_SAGA_ID);
            consumer(userService, writer).onSagaEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"ReaderLoansVerified\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"readerNumber\":\"2026/999\",\"username\":\"missing@mail.com\"}}",
                    UUID.randomUUID(), RF2_SAGA_ID));
        });
    }

    private static UserSagaEventConsumer consumer(UserService userService, OutboxWriter writer) {
        return new UserSagaEventConsumer(userService, processor(),
                new DomainEventParser(OutboxCapture.objectMapper()), writer, new RabbitmqProperties());
    }

    /** Reproduces IdempotentEventProcessor business-rejection routing without requiring a database transaction. */
    @SuppressWarnings("unchecked")
    private static IdempotentEventProcessor processor() {
        IdempotentEventProcessor processor = mock(IdempotentEventProcessor.class);
        doAnswer(invocation -> {
            Runnable action = invocation.getArgument(2);
            Consumer<RuntimeException> onRejection = invocation.getArgument(3);
            try {
                action.run();
            } catch (NotFoundException | ConflictException | IllegalArgumentException rejection) {
                onRejection.accept(rejection);
            }
            return true;
        }).when(processor).process(any(DomainEventEnvelope.class), anyString(), any(Runnable.class),
                any(Consumer.class));
        return processor;
    }
}
