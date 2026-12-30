package pt.psoft.g1.psoftg1.experiments.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.experiments.model.ExperimentRun;
import pt.psoft.g1.psoftg1.experiments.model.Variant;
import pt.psoft.g1.psoftg1.experiments.repositories.ExposureRepository.Totals;
import pt.psoft.g1.psoftg1.experiments.services.ExperimentService;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationService;
import pt.psoft.g1.psoftg1.shared.api.AuthenticatedUser;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

/** Starts, stops, decides and measures the A/B experiments, for the staff (see SecurityConfig). */
@Tag(name = "Experiments", description = "A/B experiments, controlled without a deployment")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/lendings/experiments/{experiment}/runs")
public class ExperimentController {

    private final ExperimentService service;

    public record StartRequest(@NotNull @Min(1) @Max(100) Integer participation, boolean aaTest,
                               @NotBlank @Size(max = ExperimentRun.MAX_REASON) String reason) {
    }

    public record DecideRequest(@NotNull Variant decision,
                                @NotBlank @Size(max = ExperimentRun.MAX_REASON) String reason) {
    }

    public record RunView(String experiment, int run, boolean running, int participation, boolean aaTest,
                          Variant baseline, String startedBy, Instant startedAt, String startReason, Instant endedAt,
                          Variant decision, String decidedBy, Instant decidedAt, String decisionReason) {

        static RunView of(ExperimentRun r) {
            return new RunView(r.getExperiment(), r.getRun(), r.isRunning(), r.getParticipation(), r.isAaTest(),
                    r.getBaseline(), r.getStartedBy(), r.getStartedAt(), r.getStartReason(), r.getEndedAt(),
                    r.getDecision(), r.getDecidedBy(), r.getDecidedAt(), r.getDecisionReason());
        }
    }

    /**
     * @param readers     readers who saw the variant at least once
     * @param conversions of those, how many borrowed a recommended book
     * @param borrowers   of those, how many borrowed any book
     */
    public record VariantView(Variant variant, long readers, long views, long conversions, long borrowers,
                              long lendings) {

        static VariantView of(Variant variant, List<Totals> totals) {
            return totals.stream().filter(t -> t.getVariant() == variant).findFirst()
                    .map(t -> new VariantView(variant, t.getReaders(), t.getViews(), t.getConversions(),
                            t.getBorrowers(), t.getLendings()))
                    .orElseGet(() -> new VariantView(variant, 0, 0, 0, 0, 0));
        }
    }

    public record ResultsView(RunView run, List<VariantView> variants) {
    }

    @Operation(summary = "Gets every run, from the most recent")
    @GetMapping
    public List<RunView> runs(@PathVariable("experiment") final String experiment) {
        return service.runs(known(experiment)).stream().map(RunView::of).toList();
    }

    @Operation(summary = "Starts a run. 409 while another is in progress")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RunView start(final Authentication authentication, @PathVariable("experiment") final String experiment,
            @Valid @RequestBody final StartRequest request) {
        return RunView.of(service.start(known(experiment), request.participation(), request.aaTest(),
                AuthenticatedUser.username(authentication), request.reason()));
    }

    @Operation(summary = "Chooses what everyone gets from now on. Ends the run if it is in progress")
    @PatchMapping("/{run}")
    public RunView decide(final Authentication authentication, @PathVariable("experiment") final String experiment,
            @PathVariable("run") final int run, @Valid @RequestBody final DecideRequest request) {
        return RunView.of(service.decide(known(experiment), run, request.decision(),
                AuthenticatedUser.username(authentication), request.reason()));
    }

    @Operation(summary = "Counts of a run by variant, one per reader")
    @GetMapping("/{run}/results")
    public ResultsView results(@PathVariable("experiment") final String experiment,
            @PathVariable("run") final int run) {
        ExperimentRun found = service.get(known(experiment), run);
        List<Totals> totals = service.totals(found);
        return new ResultsView(RunView.of(found),
                Stream.of(Variant.values()).map(v -> VariantView.of(v, totals)).toList());
    }

    private static String known(String experiment) {
        if (!RecommendationService.EXPERIMENT.equals(experiment)) {
            throw new NotFoundException("Experiment not found: " + experiment);
        }
        return experiment;
    }
}
