package pt.psoft.g1.psoftg1.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Keeps the replica answering for {@code lms.shutdown.drain-delay} after SIGTERM, before Tomcat closes its port.
 * Spring already refuses readiness at that point, so the gateway takes the replica out of rotation while the requests
 * that still arrive are served. Without the delay, an update of the service drops the requests sent to the old replica
 * until the next health check of the gateway. The delay has to cover that interval; 0 (the default) turns it off.
 */
@Component
public class ShutdownDrain implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(ShutdownDrain.class);

    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final Duration delay;
    private final Sleeper sleeper;
    private volatile boolean running;

    @Autowired
    public ShutdownDrain(@Value("${lms.shutdown.drain-delay:0s}") Duration delay) {
        this(delay, Thread::sleep);
    }

    ShutdownDrain(Duration delay, Sleeper sleeper) {
        this.delay = delay;
        this.sleeper = sleeper;
    }

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        running = false;
        if (delay.isZero() || delay.isNegative()) {
            return;
        }
        log.info("Draining for {} ms before closing the HTTP port", delay.toMillis());
        try {
            sleeper.sleep(delay);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /** The highest phase stops first: before the graceful shutdown of the web server (DEFAULT_PHASE - 1024). */
    @Override
    public int getPhase() {
        return DEFAULT_PHASE;
    }
}
