package pt.psoft.g1.psoftg1.experiments.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.experiments.model.Bucket;
import pt.psoft.g1.psoftg1.experiments.model.ExperimentRun;
import pt.psoft.g1.psoftg1.experiments.model.Exposure;
import pt.psoft.g1.psoftg1.experiments.model.Variant;
import pt.psoft.g1.psoftg1.experiments.repositories.ExperimentRunRepository;
import pt.psoft.g1.psoftg1.experiments.repositories.ExposureRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A/B experiments started, stopped and decided at runtime. As in the features, the state is read from the database in
 * every use: after a stop is confirmed, no replica starts another request with the experiment running.
 */
@Service
@RequiredArgsConstructor
public class ExperimentService {

    private static final Logger log = LoggerFactory.getLogger(ExperimentService.class);

    private final ExperimentRunRepository runs;
    private final ExposureRepository exposures;
    private final Clock clock;

    /** How long after the last view a lending still counts as a conversion. */
    @Value("${lms.experiments.attribution-window:7d}")
    private Duration attributionWindow = Duration.ofDays(7);

    /**
     * @param readerNumber null for whoever is not a reader
     * @param exclusion    why this reader cannot enter now, asked only for who is not in yet: a reader who already saw
     *                     a variant stays until the end, otherwise the groups would change after the treatment
     */
    @Transactional(readOnly = true)
    public Assignment assign(String experiment, String readerNumber, Supplier<Optional<String>> exclusion) {
        ExperimentRun run = runs.findFirstByExperimentOrderByRunDesc(experiment).orElse(null);
        if (run == null || !run.isRunning()) {
            return Assignment.out(run, run == null ? Variant.A : run.everyoneElse(), "not_running");
        }
        if (readerNumber == null) {
            return Assignment.out(run, run.everyoneElse(), "not_a_reader");
        }
        Bucket bucket = Bucket.of(experiment, run.getRun(), readerNumber);
        if (bucket.sample() >= run.getParticipation()) {
            return Assignment.out(run, run.everyoneElse(), "not_sampled");
        }
        if (!exposures.existsById(Exposure.id(run, readerNumber))) {
            Optional<String> reason = exclusion.get();
            if (reason.isPresent()) {
                return Assignment.out(run, run.everyoneElse(), reason.get());
            }
        }
        return Assignment.in(run, bucket.variant());
    }

    @Transactional
    public void shown(Assignment assignment, String readerNumber, List<String> items) {
        ExperimentRun run = assignment.run();
        String id = Exposure.id(run, readerNumber);
        Instant now = Instant.now(clock);
        exposures.enter(id, run.getExperiment(), run.getRun(), readerNumber, assignment.group().name(), now);
        exposures.view(id, Exposure.shown(items), now);
    }

    /** @return true when the lending is the conversion of a reader of the run in progress */
    @Transactional
    public boolean borrowed(String experiment, String readerNumber, String item) {
        ExperimentRun run = runs.findFirstByExperimentOrderByRunDesc(experiment).orElse(null);
        if (run == null || !run.isRunning()) {
            return false;
        }
        String id = Exposure.id(run, readerNumber);
        if (exposures.lending(id) == 0) {
            return false;
        }
        Instant now = Instant.now(clock);
        return exposures.convert(id, item, now.minus(attributionWindow), now) > 0;
    }

    @Transactional
    public ExperimentRun start(String experiment, int participation, boolean aaTest, String startedBy, String reason) {
        ExperimentRun last = runs.findFirstByExperimentOrderByRunDesc(experiment).orElse(null);
        if (last != null && last.isRunning()) {
            throw new ConflictException("Run " + last.getRun() + " of " + experiment + " is still in progress");
        }
        ExperimentRun run = runs.saveAndFlush(
                ExperimentRun.start(experiment, last, participation, aaTest, startedBy, reason, Instant.now(clock)));
        log.warn("experiment_started run={} participation={} aaTest={}", run.getId(), participation, aaTest);
        return run;
    }

    /** Only the last run: the others no longer decide what is served. */
    @Transactional
    public ExperimentRun decide(String experiment, int number, Variant decision, String decidedBy, String reason) {
        ExperimentRun run = get(experiment, number);
        if (runs.findFirstByExperimentOrderByRunDesc(experiment).orElseThrow().getRun() != number) {
            throw new ConflictException("Run " + number + " of " + experiment + " is not the last one");
        }
        Variant before = run.everyoneElse();
        run.decide(decision, decidedBy, reason, Instant.now(clock));
        ExperimentRun saved = runs.saveAndFlush(run);
        log.warn("experiment_decided run={} before={} after={}", run.getId(), before, decision);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ExperimentRun> runs(String experiment) {
        return runs.findByExperimentOrderByRunDesc(experiment);
    }

    @Transactional(readOnly = true)
    public ExperimentRun get(String experiment, int run) {
        return runs.findById(experiment + "#" + run)
                .orElseThrow(() -> new NotFoundException("Run not found: " + experiment + " " + run));
    }

    @Transactional(readOnly = true)
    public List<ExposureRepository.Totals> totals(ExperimentRun run) {
        return exposures.totals(run.getExperiment(), run.getRun());
    }
}
