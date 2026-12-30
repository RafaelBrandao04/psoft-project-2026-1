package pt.psoft.g1.psoftg1.lendingmanagement.recommendations;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pt.psoft.g1.psoftg1.experiments.services.Assignment;
import pt.psoft.g1.psoftg1.experiments.services.ExperimentService;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationRanking.Candidate;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.replicas.model.ReaderReplica;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Books a reader can borrow now and never borrowed, ordered by the variant of the experiment (ISSUE-24 / #53). The
 * experiment never gets in the way of who is using the library: if recording it fails, the answer is the same and the
 * failure is counted.
 */
@Service
@RequiredArgsConstructor
public class RecommendationService {

    public static final String EXPERIMENT = "lending-recommendations";
    public static final int SIZE = 3;
    static final String NO_GROUP = "none";

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final ExperimentService experiments;
    private final ReaderReplicaRepository readers;
    private final LendingRepository lendings;
    private final BookReplicaRepository books;
    private final MeterRegistry meters;

    /** @param username of a reader, or null for the staff, who get what the readers outside the experiment do */
    public List<Candidate> recommend(String username) {
        Timer.Sample time = Timer.start(meters);
        ReaderReplica reader = username == null ? null : readers.findByUsername(username).orElse(null);
        String readerNumber = reader == null ? null : reader.getReaderNumber();
        List<Lending> history = reader == null ? List.of() : lendings.findByReaderNumber(readerNumber);
        Assignment assignment = experiments.assign(EXPERIMENT, readerNumber, () -> exclusion(reader, history));

        Set<String> alreadyBorrowed = history.stream().map(Lending::getIsbn).collect(Collectors.toSet());
        List<Candidate> candidates = books.findLendable().stream()
                .filter(book -> !alreadyBorrowed.contains(book.isbn())).toList();
        List<Candidate> recommended = RecommendationRanking.rank(assignment.served(), candidates,
                history.stream().map(Lending::getGenre).toList(), SIZE);

        if (assignment.included()) {
            record("view", () -> experiments.shown(assignment, readerNumber,
                    recommended.stream().map(Candidate::isbn).toList()));
        }
        String group = assignment.included() ? assignment.group().name() : NO_GROUP;
        meters.counter("experiment_requests", "experiment", EXPERIMENT, "group", group, "reason", assignment.reason())
                .increment();
        time.stop(Timer.builder("experiment_duration").tag("experiment", EXPERIMENT).tag("group", group)
                .register(meters));
        return recommended;
    }

    /** After a lending: whoever saw the book in the recommendations and borrowed it is a conversion. */
    public void afterLending(Lending lending) {
        record("lending", () -> {
            if (experiments.borrowed(EXPERIMENT, lending.getReaderNumber(), lending.getIsbn())) {
                meters.counter("experiment_conversions", "experiment", EXPERIMENT).increment();
            }
        });
    }

    /** Known before the variant is chosen, so it takes the same kind of reader out of both groups. */
    private static Optional<String> exclusion(ReaderReplica reader, List<Lending> history) {
        if (reader.lendingRefusal() != null) {
            return Optional.of("cannot_borrow");
        }
        // Without history B is equal to A: these readers would only hide the difference
        return history.isEmpty() ? Optional.of("no_history") : Optional.empty();
    }

    private void record(String step, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            meters.counter("experiment_errors", "experiment", EXPERIMENT, "step", step).increment();
            log.warn("experiment_error experiment={} step={}", EXPERIMENT, step, ex);
        }
    }
}
