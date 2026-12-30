package pt.psoft.g1.psoftg1.lendingmanagement.eligibility;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.features.services.FeatureSwitchService;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Shadow execution of the eligibility while it is dark: for each lending that was accepted or refused, asks the new
 * code what it would have said and counts whether it agrees. The answer is never shown to anyone.
 *
 * <p>It runs after the lending, in one thread of its own with a short queue: it cannot delay or fail a lending, and
 * under load the comparisons that do not fit are dropped instead of competing with the requests.
 */
@Component
public class LendingEligibilityShadow implements DisposableBean {

    public static final String FEATURE = "lending-eligibility";
    static final String COMPARISONS = "feature_shadow_comparisons";
    static final String DURATION = "feature_shadow_duration";

    private static final Logger log = LoggerFactory.getLogger(LendingEligibilityShadow.class);
    private static final int QUEUE = 100;

    private final FeatureSwitchService features;
    private final LendingEligibilityService eligibility;
    private final MeterRegistry meters;
    private final Executor executor;

    @Autowired
    public LendingEligibilityShadow(FeatureSwitchService features, LendingEligibilityService eligibility,
            MeterRegistry meters) {
        this(features, eligibility, meters, new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(QUEUE), task -> {
                    Thread thread = new Thread(task, "eligibility-shadow");
                    thread.setDaemon(true);
                    return thread;
                }));
    }

    LendingEligibilityShadow(FeatureSwitchService features, LendingEligibilityService eligibility,
            MeterRegistry meters, Executor executor) {
        this.features = features;
        this.eligibility = eligibility;
        this.meters = meters;
        this.executor = executor;
        // From the start, so that "0 mismatches" is not mistaken for "not measured"
        for (String outcome : new String[] {"match", "mismatch", "error", "dropped"}) {
            counter(outcome);
        }
    }

    public void afterCreated(Lending lending) {
        submit(() -> {
            LendingEligibility predicted =
                    eligibility.checkIgnoring(lending.getReaderNumber(), lending.getLendingNumber());
            compared(predicted.agreesWith(lending), "lending " + lending.getLendingNumber() + " created with "
                    + lending.getPolicyName() + " until " + lending.getLimitDate(), predicted);
        });
    }

    public void afterRefused(String readerNumber) {
        submit(() -> {
            LendingEligibility predicted = eligibility.check(readerNumber);
            compared(!predicted.eligible(), "lending refused", predicted);
        });
    }

    private void submit(Runnable comparison) {
        try {
            executor.execute(() -> run(comparison));
        } catch (RejectedExecutionException ex) {
            counter("dropped").increment();
        }
    }

    private void run(Runnable comparison) {
        try {
            if (features.get(FEATURE).runsInShadow()) {
                Timer.builder(DURATION).tag("feature", FEATURE).register(meters).record(comparison);
            }
        } catch (RuntimeException ex) {
            counter("error").increment();
            log.warn("feature_shadow_error feature={}", FEATURE, ex);
        }
    }

    private void compared(boolean agrees, String actual, LendingEligibility predicted) {
        counter(agrees ? "match" : "mismatch").increment();
        if (!agrees) {
            log.warn("feature_shadow_mismatch feature={} actual=[{}] predicted=[eligible={} policy={} limitDate={}]",
                    FEATURE, actual, predicted.eligible(), predicted.policy(), predicted.limitDate());
        }
    }

    private Counter counter(String outcome) {
        return Counter.builder(COMPARISONS).tag("feature", FEATURE).tag("outcome", outcome).register(meters);
    }

    @Override
    public void destroy() {
        if (executor instanceof ExecutorService service) {
            service.shutdownNow();
        }
    }
}
