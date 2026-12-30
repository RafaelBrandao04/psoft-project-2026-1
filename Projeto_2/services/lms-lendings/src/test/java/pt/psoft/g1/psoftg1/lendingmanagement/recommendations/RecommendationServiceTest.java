package pt.psoft.g1.psoftg1.lendingmanagement.recommendations;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import pt.psoft.g1.psoftg1.experiments.model.ExperimentRun;
import pt.psoft.g1.psoftg1.experiments.model.Variant;
import pt.psoft.g1.psoftg1.experiments.services.Assignment;
import pt.psoft.g1.psoftg1.experiments.services.ExperimentService;
import pt.psoft.g1.psoftg1.lendingmanagement.model.TestLendings;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationRanking.Candidate;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** An experiment that cannot be recorded never reaches who is using the library. */
class RecommendationServiceTest {

    private final ExperimentService experiments = mock(ExperimentService.class);
    private final ReaderReplicaRepository readers = mock(ReaderReplicaRepository.class);
    private final LendingRepository lendings = mock(LendingRepository.class);
    private final BookReplicaRepository books = mock(BookReplicaRepository.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final RecommendationService service =
            new RecommendationService(experiments, readers, lendings, books, meters);

    @Test
    void aViewThatCannotBeRecordedStillAnswersAndIsCounted() {
        ExperimentRun run = ExperimentRun.start(RecommendationService.EXPERIMENT, null, 100, false, "maria", "why",
                Instant.EPOCH);
        when(readers.findByUsername("ana")).thenReturn(Optional.of(new ReaderReplica("2026/1")));
        when(lendings.findByReaderNumber("2026/1")).thenReturn(List.of());
        when(books.findLendable()).thenReturn(List.of(new Candidate("1", "Livro", "Infantil", 1)));
        when(experiments.assign(any(), eq("2026/1"), any()))
                .thenReturn(new Assignment(run, Variant.B, Variant.B, "included"));
        doThrow(new DataAccessResourceFailureException("down")).when(experiments).shown(any(), any(), any());

        assertThat(service.recommend("ana")).extracting(Candidate::isbn).containsExactly("1");
        assertThat(errors("view")).isEqualTo(1);
    }

    @Test
    void aConversionThatCannotBeRecordedDoesNotFailTheLending() {
        when(experiments.borrowed(any(), any(), any())).thenThrow(new DataAccessResourceFailureException("down"));
        assertThatCode(() -> service.afterLending(TestLendings.activeOnTime())).doesNotThrowAnyException();
        assertThat(errors("lending")).isEqualTo(1);
    }

    private double errors(String step) {
        return meters.get("experiment_errors").tag("step", step).counter().count();
    }
}
