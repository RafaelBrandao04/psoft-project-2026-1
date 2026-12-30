package pt.psoft.g1.psoftg1.configuration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.context.WebServerGracefulShutdownLifecycle;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ShutdownDrainTest {

    private final List<Duration> slept = new ArrayList<>();

    @AfterEach
    void clearInterrupt() {
        Thread.interrupted();
    }

    @Test
    void waitsForTheDelayBeforeTheRestOfTheShutdown() {
        ShutdownDrain drain = new ShutdownDrain(Duration.ofSeconds(10), slept::add);
        drain.start();
        assertThat(drain.isRunning()).isTrue();

        drain.stop();

        assertThat(slept).containsExactly(Duration.ofSeconds(10));
        assertThat(drain.isRunning()).isFalse();
    }

    @Test
    void doesNotWaitWhenTheDelayIsZero() {
        ShutdownDrain drain = new ShutdownDrain(Duration.ZERO, slept::add);
        drain.start();
        drain.stop();
        assertThat(slept).isEmpty();
    }

    @Test
    void stopsBeforeTheWebServer() {
        assertThat(new ShutdownDrain(Duration.ZERO).getPhase())
                .isGreaterThan(WebServerGracefulShutdownLifecycle.SMART_LIFECYCLE_PHASE);
    }

    @Test
    void keepsTheInterruptWhenTheWaitIsCutShort() {
        ShutdownDrain drain = new ShutdownDrain(Duration.ofSeconds(10), d -> {
            throw new InterruptedException();
        });
        drain.start();
        drain.stop();
        assertThat(Thread.currentThread().isInterrupted()).isTrue();
    }
}
