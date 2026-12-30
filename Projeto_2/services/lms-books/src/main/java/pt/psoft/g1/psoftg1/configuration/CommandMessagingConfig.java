package pt.psoft.g1.psoftg1.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Durable queues of the command side, each with its Dead-Letter Queue (TM-04). All command replicas consume the same
 * queues (competing consumers), so each event is handled by one of them.
 */
@Configuration
@RequiredArgsConstructor
public class CommandMessagingConfig {

    private final RabbitmqProperties props;

    /** After the last attempt an event goes to the DLQ, except when what failed was the database. */
    @Bean
    public MessageRecoverer commandEventRecoverer(EventConsumption consumption) {
        MessageRecoverer toDeadLetterQueue = new RejectAndDontRequeueRecoverer();
        return (message, cause) -> {
            if (EventConsumption.isDatabaseOutage(cause)) {
                consumption.pause();
                throw new ImmediateRequeueAmqpException("Database unavailable", cause);
            }
            toDeadLetterQueue.recover(message, cause);
        };
    }

    @Bean
    public Declarables booksSagasQueue(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        RabbitmqProperties.RoutingKeys keys = props.getRoutingKeys();
        return queueWithBindings(props.getQueues().getSagas(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getGenreConsolidationReadersUpdated(), keys.getGenreConsolidationReadersFailed());
    }

    @Bean
    public Declarables catalogSnapshotQueue(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        return queueWithBindings(props.getQueues().getCatalogSnapshot(), lmsEventsExchange, lmsDeadLetterExchange,
                props.getRoutingKeys().getCatalogSnapshotRequested());
    }

    @Bean
    public Declarables booksInventoryQueue(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        RabbitmqProperties.RoutingKeys keys = props.getRoutingKeys();
        return queueWithBindings(props.getQueues().getInventory(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getBookCopyLossReported(), keys.getBookCopyLossCancelled(),
                keys.getLendingCreated(), keys.getLendingReturned());
    }

    private Declarables queueWithBindings(String name, TopicExchange exchange, DirectExchange dlx,
            String... routingKeys) {
        Queue queue = RabbitmqConfig.durableWithDeadLetter(name, props.getDlx());
        Queue dlq = RabbitmqConfig.deadLetterQueue(name);
        List<org.springframework.amqp.core.Declarable> declarables = new ArrayList<>(List.of(queue, dlq,
                BindingBuilder.bind(dlq).to(dlx).with(name + ".dlq")));
        for (String key : routingKeys) {
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(key);
            declarables.add(binding);
        }
        return new Declarables(declarables);
    }
}
