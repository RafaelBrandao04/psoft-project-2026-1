package pt.psoft.g1.psoftg1.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.RetryContext;
import org.springframework.retry.policy.SimpleRetryPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Durable queues of lms-lendings, each with its Dead-Letter Queue, bound to the shared topic exchange (TM-04).
 * Same conventions as lms-readers and lms-books: DLX "lms.events.dlx", DLQ named "&lt;queue&gt;.dlq".
 */
@Configuration
@RequiredArgsConstructor
public class RabbitmqConfig {

    private final RabbitmqProperties props;

    /**
     * A malformed event cannot be fixed by retrying: it goes straight to the DLQ. Without the database it is not
     * retried either, but goes back to the queue ({@link #eventRecoverer}).
     */
    @Bean
    public RabbitRetryTemplateCustomizer listenerRetryCustomizer(RabbitProperties rabbitProperties) {
        int maxAttempts = rabbitProperties.getListener().getSimple().getRetry().getMaxAttempts();
        return (target, retryTemplate) -> {
            if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
                retryTemplate.setRetryPolicy(new SimpleRetryPolicy(maxAttempts,
                        Map.of(IllegalArgumentException.class, false), true, true) {
                    @Override
                    public boolean canRetry(RetryContext context) {
                        return !EventConsumption.isDatabaseOutage(context.getLastThrowable())
                                && super.canRetry(context);
                    }
                });
            }
        };
    }

    /** After the last attempt an event goes to the DLQ, except when what failed was the database. */
    @Bean
    public MessageRecoverer eventRecoverer(EventConsumption consumption) {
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
    public TopicExchange lmsEventsExchange() {
        return new TopicExchange(props.getExchange(), true, false);
    }

    @Bean
    public DirectExchange lmsDeadLetterExchange() {
        return new DirectExchange(props.getDlx(), true, false);
    }

    @Bean
    public Declarables lendingsTopology(TopicExchange lmsEventsExchange, DirectExchange lmsDeadLetterExchange) {
        RabbitmqProperties.RoutingKeys keys = props.getRoutingKeys();
        List<org.springframework.amqp.core.Declarable> declarables = new ArrayList<>();
        declare(declarables, props.getQueues().getCatalog(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getBookCreated(), keys.getBookUpdated(), keys.getBookCopyAdded(),
                keys.getBookCopyStatusChanged());
        declare(declarables, props.getQueues().getReaders(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getReaderRegistered(), keys.getReaderUpdated());
        declare(declarables, props.getQueues().getSagas(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getReaderClosureRequested(), keys.getReaderMembershipClosed(),
                keys.getReaderClosureCancelled(), keys.getBookCopyMarkedLost(), keys.getBookCopyMarkLostFailed(),
                keys.getReaderBlocked(), keys.getReaderBlockFailed());
        declare(declarables, props.getQueues().getSnapshots(), lmsEventsExchange, lmsDeadLetterExchange,
                keys.getLibrarySnapshotRequested());
        return new Declarables(declarables);
    }

    private static void declare(List<org.springframework.amqp.core.Declarable> declarables, String queueName,
            TopicExchange exchange, DirectExchange dlx, String... routingKeys) {
        String dlqName = queueName + ".dlq";
        Queue queue = QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlx.getName())
                .withArgument("x-dead-letter-routing-key", dlqName)
                .build();
        Queue dlq = QueueBuilder.durable(dlqName).build();
        declarables.add(queue);
        declarables.add(dlq);
        declarables.add(BindingBuilder.bind(dlq).to(dlx).with(dlqName));
        for (String routingKey : routingKeys) {
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(routingKey);
            declarables.add(binding);
        }
    }
}
