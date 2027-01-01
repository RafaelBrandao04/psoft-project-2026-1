package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging.ReaderDomainEventsConsumer;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.GenreConsolidationAuditRepository;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderNumberAllocator;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.CreateReaderRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderAccountClient;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderServiceImpl;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Every domain/Saga message lms-readers currently publishes, indexed by the shared CDC interaction description
 * "a(n) <eventType> event". Each method invokes the real consumer or service that writes into the Outbox.
 */
public class ReadersMessageProviders {

    private static final UUID RF1_SAGA_ID = UUID.fromString("7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11");
    private static final UUID RF3_SAGA_ID = UUID.fromString("9999cccc-8888-4777-8666-555544443333");

    // RF1 Saga replies to lms-books

    @PactVerifyProvider("a GenreConsolidationReadersUpdated event")
    public MessageAndMetadata genreConsolidationReadersUpdated() {
        return OutboxCapture.single(writer -> {
            ReaderService service = mock(ReaderService.class);
            when(service.consolidateGenreInterests(RF1_SAGA_ID, "Infantil", "Juvenil")).thenReturn(3);
            consumer(service, writer).onGenreEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"GenreConsolidationRequested\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"sourceGenre\":\"Infantil\",\"targetGenre\":\"Juvenil\"}}",
                    UUID.randomUUID(), RF1_SAGA_ID));
        });
    }

    @PactVerifyProvider("a GenreConsolidationReadersFailed event")
    public MessageAndMetadata genreConsolidationReadersFailed() {
        return OutboxCapture.single(writer -> {
            ReaderService service = mock(ReaderService.class);
            when(service.consolidateGenreInterests(RF1_SAGA_ID, "Infantil", "Juvenil"))
                    .thenThrow(new IllegalArgumentException("Genre 'Infantil' cannot be consolidated"));
            consumer(service, writer).onGenreEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"GenreConsolidationRequested\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"sourceGenre\":\"Infantil\",\"targetGenre\":\"Juvenil\"}}",
                    UUID.randomUUID(), RF1_SAGA_ID));
        });
    }

    // Reader lifecycle projection events for lms-lendings

    @PactVerifyProvider("a ReaderRegistered event")
    public MessageAndMetadata readerRegistered() {
        return OutboxCapture.single(writer -> {
            ReaderRepository repo = mock(ReaderRepository.class);
            ReaderNumberAllocator allocator = mock(ReaderNumberAllocator.class);
            when(repo.findByUsername("reader4@mail.com")).thenReturn(Optional.empty());
            when(allocator.nextFor(anyInt())).thenReturn(4);
            when(repo.saveAndFlush(any(ReaderDetails.class))).thenAnswer(ReadersMessageProviders::flushed);

            CreateReaderRequest req = new CreateReaderRequest();
            req.setUsername("reader4@mail.com");
            req.setPassword("Password123!");
            req.setFullName("Ana Silva");
            req.setBirthDate("2000-05-10");
            req.setPhoneNumber("912345678");
            req.setGdpr(true);
            req.setInterestList(List.of("Romance"));

            readerService(repo, allocator, writer).createForExistingAccount(req, null);
        });
    }

    @PactVerifyProvider("a ReaderUpdated event")
    public MessageAndMetadata readerUpdated() {
        return OutboxCapture.single(writer -> {
            ReaderRepository repo = mock(ReaderRepository.class);
            ReaderDetails existing = new ReaderDetails(4, "reader4@mail.com", "Ana Silva", "2000-05-10",
                    "912345678", true, false, false, null, List.of("Romance"), 12);
            when(repo.findByUsername("reader4@mail.com")).thenReturn(Optional.of(existing));
            when(repo.saveAndFlush(any(ReaderDetails.class))).thenAnswer(ReadersMessageProviders::flushed);

            readerService(repo, mock(ReaderNumberAllocator.class), writer)
                    .syncUserIdentity("reader4@mail.com", "reader4@mail.com", "Ana Maria Silva",
                            Instant.parse("2026-12-22T09:30:00Z"));
        });
    }

    // RF3 Saga replies to lms-lendings

    @PactVerifyProvider("a ReaderBlocked event")
    public MessageAndMetadata readerBlocked() {
        return OutboxCapture.single(writer -> {
            ReaderService service = mock(ReaderService.class);
            when(service.blockReaderForLoss(RF3_SAGA_ID, "2026/4", "Lost copy on lending 2026/15")).thenReturn(true);
            consumer(service, writer).onSagaEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"BookCopyLossReported\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"lendingNumber\":\"2026/15\",\"readerNumber\":\"2026/4\"}}",
                    UUID.randomUUID(), RF3_SAGA_ID));
        });
    }

    @PactVerifyProvider("a ReaderBlockFailed event")
    public MessageAndMetadata readerBlockFailed() {
        return OutboxCapture.single(writer -> {
            ReaderService service = mock(ReaderService.class);
            doThrow(new NotFoundException("Reader not found: 2026/999"))
                    .when(service).blockReaderForLoss(RF3_SAGA_ID, "2026/999", "Lost copy on lending 2026/15");
            consumer(service, writer).onSagaEventMessage(String.format(
                    "{\"eventId\":\"%s\",\"eventType\":\"BookCopyLossReported\",\"payload\":{"
                            + "\"sagaId\":\"%s\",\"lendingNumber\":\"2026/15\",\"readerNumber\":\"2026/999\"}}",
                    UUID.randomUUID(), RF3_SAGA_ID));
        });
    }

    // RF2 Saga events (initiator in lms-readers, TM-09)

    @PactVerifyProvider("a ReaderClosureRequested event")
    public MessageAndMetadata readerClosureRequested() {
        return OutboxCapture.single(writer -> {
            ReaderRepository repo = mock(ReaderRepository.class);
            pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository sagaRepo =
                    mock(pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository.class);
            ReaderDetails existing = new ReaderDetails(4, "reader4@mail.com", "Ana Silva", "2000-05-10",
                    "912345678", true, false, false, null, List.of("Romance"), 12);
            when(repo.findByReaderNumberForUpdate(existing.getReaderNumber())).thenReturn(Optional.of(existing));
            when(sagaRepo.existsByReaderNumberAndStatus(existing.getReaderNumber(),
                    pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSagaStatus.PENDING)).thenReturn(false);
            when(repo.save(any(ReaderDetails.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(sagaRepo.save(any(pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            closureService(repo, sagaRepo, writer).start(existing.getReaderNumber());
        });
    }

    @PactVerifyProvider("a ReaderMembershipClosed event")
    public MessageAndMetadata readerMembershipClosed() {
        return OutboxCapture.single(writer -> {
            ReaderRepository repo = mock(ReaderRepository.class);
            pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository sagaRepo =
                    mock(pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository.class);
            ReaderDetails existing = new ReaderDetails(4, "reader4@mail.com", "Ana Silva", "2000-05-10",
                    "912345678", true, false, false, null, List.of("Romance"), 12);
            existing.requestClosure();
            UUID sagaId = UUID.fromString("f9e8d7c6-b5a4-4321-9876-543210fedcba");
            pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga saga =
                    new pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga(
                            sagaId, existing.getReaderNumber(), existing.getUsername(),
                            Instant.parse("2026-12-28T12:00:00Z"), java.time.Duration.ofSeconds(60));
            saga.markLoansVerified();
            when(sagaRepo.findBySagaIdForUpdate(sagaId)).thenReturn(Optional.of(saga));
            when(repo.findByReaderNumberForUpdate(existing.getReaderNumber())).thenReturn(Optional.of(existing));
            when(repo.save(any(ReaderDetails.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(sagaRepo.save(any(pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            closureService(repo, sagaRepo, writer).onUserAccountDisabled(sagaId);
        });
    }

    @PactVerifyProvider("a ReaderClosureCancelled event")
    public MessageAndMetadata readerClosureCancelled() {
        return OutboxCapture.ofType("ReaderClosureCancelled", writer -> {
            ReaderRepository repo = mock(ReaderRepository.class);
            pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository sagaRepo =
                    mock(pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository.class);
            ReaderDetails existing = new ReaderDetails(4, "reader4@mail.com", "Ana Silva", "2000-05-10",
                    "912345678", true, false, false, null, List.of("Romance"), 12);
            existing.requestClosure();
            UUID sagaId = UUID.fromString("f9e8d7c6-b5a4-4321-9876-543210fedcba");
            pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga saga =
                    new pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga(
                            sagaId, existing.getReaderNumber(), existing.getUsername(),
                            Instant.parse("2026-12-28T12:00:00Z"), java.time.Duration.ofSeconds(60));
            when(sagaRepo.findBySagaIdForUpdate(sagaId)).thenReturn(Optional.of(saga));
            when(repo.findByReaderNumberForUpdate(existing.getReaderNumber())).thenReturn(Optional.of(existing));
            when(repo.save(any(ReaderDetails.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(repo.saveAndFlush(any(ReaderDetails.class))).thenAnswer(ReadersMessageProviders::flushed);
            when(sagaRepo.save(any(pt.psoft.g1.psoftg1.readermanagement.model.ReaderClosureSaga.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            closureService(repo, sagaRepo, writer).onUserAccountDisableFailed(sagaId, "User not found");
        });
    }

    private static pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService closureService(
            ReaderRepository repo,
            pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderClosureSagaRepository sagaRepo,
            OutboxWriter writer) {
        return new pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService(
                repo, sagaRepo, writer, new RabbitmqProperties(), java.time.Duration.ofSeconds(60), 20);
    }

    private static ReaderDomainEventsConsumer consumer(ReaderService service, OutboxWriter writer) {
        return new ReaderDomainEventsConsumer(service,
                mock(pt.psoft.g1.psoftg1.readermanagement.services.ReaderClosureSagaService.class),
                mock(ReaderLendingService.class), processor(), new DomainEventParser(OutboxCapture.objectMapper()), writer, new RabbitmqProperties());
    }

    /** JPA assigns the version when it writes the reader; the event carries it. */
    private static ReaderDetails flushed(InvocationOnMock invocation) {
        ReaderDetails reader = invocation.getArgument(0);
        ReflectionTestUtils.setField(reader, "version", 1L);
        return reader;
    }

    private static ReaderServiceImpl readerService(ReaderRepository repo, ReaderNumberAllocator allocator,
            OutboxWriter writer) {
        TransactionTemplate txTemplate = new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                return action.doInTransaction(null);
            }
        };
        return new ReaderServiceImpl(repo, mock(GenreConsolidationAuditRepository.class),
                mock(ReaderLendingService.class), writer, new RabbitmqProperties(), allocator,
                mock(ReaderAccountClient.class), txTemplate);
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
