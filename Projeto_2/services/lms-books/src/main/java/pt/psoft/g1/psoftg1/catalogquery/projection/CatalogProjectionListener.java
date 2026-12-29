package pt.psoft.g1.psoftg1.catalogquery.projection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets this replica take events from the shared projection queues only while it reaches its MongoDB. Every query
 * replica competes for the same queue, so a replica that cannot write (MongoDB unreachable, or a broken version
 * during an update) would take events from the healthy ones and lose them to the DLQ. {@link ReadModelBootstrap}
 * decides: the consumption starts with the first successful check, stops with a failure and resumes with the next
 * successful check. Meanwhile the events wait in the durable queue or go to another replica.
 */
@Component
public class CatalogProjectionListener {

    static final String ID = "catalog-projection";
    static final String ACTIVITY_ID = "activity-projection";
    private static final List<String> IDS = List.of(ID, ACTIVITY_ID);
    private static final Logger log = LoggerFactory.getLogger(CatalogProjectionListener.class);

    private final RabbitListenerEndpointRegistry registry;
    private final boolean enabled;
    private final Set<String> stopping = new HashSet<>();

    /** The standard auto-startup property still turns the consumption off completely (tests without a broker). */
    public CatalogProjectionListener(RabbitListenerEndpointRegistry registry,
                                     @Value("${spring.rabbitmq.listener.simple.auto-startup:true}") boolean enabled) {
        this.registry = registry;
        this.enabled = enabled;
    }

    /** Starts consuming; does nothing if it already is, or while a stop is still finishing (the next check starts it). */
    public synchronized void resume() {
        for (String id : IDS) {
            MessageListenerContainer container = registry.getListenerContainer(id);
            if (enabled && !stopping.contains(id) && container != null && !container.isRunning()) {
                container.start();
                log.info("[BOOKS-QUERY] Consuming the events of {}", id);
            }
        }
    }

    /**
     * Stops consuming without waiting: it is called by the listener thread itself, and the container only stops after
     * that thread has returned its message to the queue.
     */
    public synchronized void pause() {
        for (String id : IDS) {
            MessageListenerContainer container = registry.getListenerContainer(id);
            if (!stopping.contains(id) && container != null && container.isRunning()) {
                stopping.add(id);
                container.stop(() -> stopped(id));
                log.warn("[BOOKS-QUERY] Read model unavailable: the events of {} stay in the queue", id);
            }
        }
    }

    private synchronized void stopped(String id) {
        stopping.remove(id);
    }
}
