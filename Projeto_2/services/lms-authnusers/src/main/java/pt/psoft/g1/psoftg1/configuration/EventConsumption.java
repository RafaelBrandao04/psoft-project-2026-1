package pt.psoft.g1.psoftg1.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagInvalidationListener;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets this replica take events from the queues only while it reaches its database (same rule as in
 * lms-lendings and lms-books). An event is not to blame for a database that is down: it goes back to the queue, where it waits or is
 * taken by another replica, instead of ending in the DLQ after the retries. The consumption stops with the first
 * failure and resumes when a check of the database succeeds. The invalidation of the feature flags is left out: it
 * does not use the database, and its queue would be deleted with the consumer.
 */
@Component
public class EventConsumption {

    private static final Logger log = LoggerFactory.getLogger(EventConsumption.class);
    private static final int CHECK_TIMEOUT_S = 2;

    private final RabbitListenerEndpointRegistry registry;
    private final DataSource dataSource;
    private final Set<MessageListenerContainer> stopping = new HashSet<>();
    private boolean paused;

    public EventConsumption(RabbitListenerEndpointRegistry registry, DataSource dataSource) {
        this.registry = registry;
        this.dataSource = dataSource;
    }

    /** Whether the failure is the database being out of reach, and not something about the event. */
    public static boolean isDatabaseOutage(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof CannotCreateTransactionException || t instanceof DataAccessResourceFailureException
                    || t instanceof SQLTransientConnectionException
                    || t instanceof SQLException sql && isConnectionState(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    /** Class 08: connection failures. 57P01 to 57P03: PostgreSQL shutting down, crashed or still starting. */
    private static boolean isConnectionState(String sqlState) {
        return sqlState != null && (sqlState.startsWith("08") || sqlState.matches("57P0[123]"));
    }

    /**
     * Stops consuming without waiting: it is called by a listener thread, and its container only stops after that
     * thread has returned the event to the queue.
     */
    public synchronized void pause() {
        if (!paused) {
            paused = true;
            log.warn("[USERS-EVENTS] Database unavailable: the events stay in the queues");
        }
        for (MessageListenerContainer container : eventContainers()) {
            if (container.isRunning() && stopping.add(container)) {
                container.stop(() -> stopped(container));
            }
        }
    }

    @Scheduled(fixedDelayString = "${lms.events.database-check-interval-ms:5000}")
    public void resumeWhenTheDatabaseAnswers() {
        if (isPaused() && databaseAnswers()) {
            resume();
        }
    }

    /** A container that is still stopping is started by the next check. */
    private synchronized void resume() {
        for (MessageListenerContainer container : eventContainers()) {
            if (!stopping.contains(container) && !container.isRunning()) {
                container.start();
            }
        }
        if (stopping.isEmpty()) {
            paused = false;
            log.info("[USERS-EVENTS] Database available: consuming the events again");
        }
    }

    private List<MessageListenerContainer> eventContainers() {
        return registry.getListenerContainerIds().stream()
                .filter(id -> !FeatureFlagInvalidationListener.LISTENER_ID.equals(id))
                .map(registry::getListenerContainer)
                .toList();
    }

    private boolean databaseAnswers() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(CHECK_TIMEOUT_S);
        } catch (SQLException ex) {
            log.debug("[USERS-EVENTS] Database still unavailable", ex);
            return false;
        }
    }

    private synchronized boolean isPaused() {
        return paused;
    }

    private synchronized void stopped(MessageListenerContainer container) {
        stopping.remove(container);
    }
}
