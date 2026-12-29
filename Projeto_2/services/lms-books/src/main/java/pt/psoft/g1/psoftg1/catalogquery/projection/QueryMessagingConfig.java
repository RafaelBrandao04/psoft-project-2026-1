package pt.psoft.g1.psoftg1.catalogquery.projection;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pt.psoft.g1.psoftg1.configuration.RabbitmqConfig;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * One durable queue for the whole query side (not one anonymous queue per replica, as in the supplied code): the
 * replicas share the work and an event published while they are down waits in the queue (TM-01, TM-04).
 */
@Configuration
@RequiredArgsConstructor
public class QueryMessagingConfig {

    private final RabbitmqProperties props;

    /** After the last attempt an event goes to the DLQ, except one returned because MongoDB cannot be reached. */
    @Bean
    public MessageRecoverer catalogProjectionRecoverer() {
        MessageRecoverer toDeadLetterQueue = new RejectAndDontRequeueRecoverer();
        return (message, cause) -> {
            for (Throwable t = cause; t != null; t = t.getCause()) {
                if (t instanceof ImmediateRequeueAmqpException requeue) {
                    throw requeue;
                }
            }
            toDeadLetterQueue.recover(message, cause);
        };
    }

    @Bean
    public Declarables catalogProjectionQueue(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        RabbitmqProperties.RoutingKeys keys = props.getRoutingKeys();
        return queueWithBindings(props.getQueues().getCatalogProjection(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getBookCreated(), keys.getBookUpdated(), keys.getAuthorCreated(), keys.getAuthorUpdated(),
                keys.getBookCopyAdded(), keys.getBookCopyStatusChanged(), keys.getBookCopyMarkedLost(),
                keys.getFeatureReleaseChanged());
    }

    /** Statistics and suggestions. Not in the catalogue queue: see {@link LibraryActivityConsumer}. */
    @Bean
    public Declarables activityProjectionQueue(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        RabbitmqProperties.RoutingKeys keys = props.getRoutingKeys();
        return queueWithBindings(props.getQueues().getActivityProjection(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getLendingCreated(), keys.getLendingReturned(), keys.getLendingHistorySnapshot(),
                keys.getReaderRegistered(), keys.getReaderUpdated(), keys.getGenreConsolidated());
    }

    private Declarables queueWithBindings(String name, TopicExchange exchange, DirectExchange dlx,
            String... routingKeys) {
        Queue queue = RabbitmqConfig.durableWithDeadLetter(name, props.getDlx());
        Queue dlq = RabbitmqConfig.deadLetterQueue(name);
        List<Declarable> declarables = new ArrayList<>(List.of(queue, dlq,
                BindingBuilder.bind(dlq).to(dlx).with(name + ".dlq")));
        for (String key : routingKeys) {
            declarables.add(BindingBuilder.bind(queue).to(exchange).with(key));
        }
        return new Declarables(declarables);
    }
}
