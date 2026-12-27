package CDC.producer;

import au.com.dius.pact.provider.MessageAndMetadata;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.model.GenreConsolidation;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreConsolidationRepository;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.genremanagement.services.GenreConsolidationService;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Saga messages of lms-books, written by the real {@link GenreConsolidationService} (RF1) and
 * {@link CatalogEventPublisher} (RF3) into the outbox, over mocked repositories.
 */
final class SagaEventMessages {

    static final String SOURCE_GENRE = "Infantil";
    static final String TARGET_GENRE = "Juvenil";
    private static final UUID SAGA_ID = UUID.fromString("7d1c3c0e-4a0b-4a43-9b8e-2f6f0d0c1a11");

    private SagaEventMessages() {
    }

    /** RF1 request to lms-readers. */
    static MessageAndMetadata genreConsolidationRequested() {
        return OutboxCapture.single(writer -> {
            Repositories repositories = new Repositories();
            when(repositories.genres.findByStringForUpdate(anyString()))
                    .thenAnswer(invocation -> Optional.of(new Genre(invocation.<String>getArgument(0))));
            when(repositories.consolidations.existsPendingInvolving(anyString(), anyString())).thenReturn(false);
            repositories.service(writer).start(SOURCE_GENRE, TARGET_GENRE);
        });
    }

    /** RF1 compensation sent to lms-readers when its reply does not arrive before the deadline. */
    static MessageAndMetadata genreConsolidationCancelled() {
        return OutboxCapture.single(writer -> {
            Repositories repositories = new Repositories();
            when(repositories.consolidations.findOverdueLocked(any(Instant.class), anyInt()))
                    .thenReturn(List.of(pendingSaga()));
            repositories.service(writer).cancelOverdue(Instant.now());
        });
    }

    /** RF1 end of the Saga, after lms-readers moved the interests and lms-books reclassified the books. */
    static MessageAndMetadata genreConsolidated() {
        return OutboxCapture.single(writer -> {
            Repositories repositories = new Repositories();
            when(repositories.consolidations.findBySagaId(SAGA_ID)).thenReturn(Optional.of(pendingSaga()));
            Genre source = new Genre(SOURCE_GENRE);
            Genre target = new Genre(TARGET_GENRE);
            when(repositories.genres.findByString(SOURCE_GENRE)).thenReturn(Optional.of(source));
            when(repositories.genres.findByString(TARGET_GENRE)).thenReturn(Optional.of(target));
            when(repositories.books.findIsbnsByGenre(source)).thenReturn(List.of());
            when(repositories.books.reassignGenre(source, target)).thenReturn(2);
            repositories.service(writer).onReadersUpdated(SAGA_ID, 3);
        });
    }

    /** RF3 reply to lms-lendings when the copy cannot be marked as lost. */
    static MessageAndMetadata copyMarkLostFailed() {
        return OutboxCapture.single(writer -> new CatalogEventPublisher(writer, new RabbitmqProperties())
                .copyMarkLostFailed(UUID.fromString("3f0c8d52-6a0e-4c58-9a4e-0d6b1a7c2e90"), "9782826012092",
                        "COPY-9782826012092-01", "Copy COPY-9782826012092-01 is already LOST"));
    }

    private static GenreConsolidation pendingSaga() {
        return new GenreConsolidation(SAGA_ID, SOURCE_GENRE, TARGET_GENRE, Instant.parse("2026-12-26T10:15:30Z"),
                Duration.ofSeconds(60));
    }

    private static final class Repositories {
        final GenreConsolidationRepository consolidations = mock(GenreConsolidationRepository.class);
        final GenreRepository genres = mock(GenreRepository.class);
        final BookRepository books = mock(BookRepository.class);

        Repositories() {
            when(consolidations.save(any(GenreConsolidation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        }

        GenreConsolidationService service(pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter writer) {
            return new GenreConsolidationService(consolidations, genres, books, writer,
                    mock(CatalogEventPublisher.class), new RabbitmqProperties(), Duration.ofSeconds(60), 20);
        }
    }
}
