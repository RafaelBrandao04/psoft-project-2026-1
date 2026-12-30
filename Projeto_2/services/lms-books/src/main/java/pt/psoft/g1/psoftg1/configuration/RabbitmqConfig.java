package pt.psoft.g1.psoftg1.configuration;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.RetryContext;
import org.springframework.retry.policy.SimpleRetryPolicy;

/**
 * Broker topology shared by both roles of lms-books: the topic exchange of the Domain Events, its Dead-Letter
 * Exchange and the listener retry policy (TM-04). Exchange and DLX are declared with the same names and arguments as
 * in lms-readers, so any service can start first. Each role declares its own durable queues.
 */
@Configuration
@RequiredArgsConstructor
public class RabbitmqConfig {

    private final RabbitmqProperties props;

    /**
     * A malformed event cannot be fixed by retrying: it goes straight to the DLQ. An event returned to the queue on
     * purpose, or that found the database down, is not retried here either: it waits in the queue or another replica
     * handles it.
     */
    @Bean
    public RabbitRetryTemplateCustomizer listenerRetryCustomizer(RabbitProperties rabbitProperties) {
        int maxAttempts = rabbitProperties.getListener().getSimple().getRetry().getMaxAttempts();
        return (target, retryTemplate) -> {
            if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
                retryTemplate.setRetryPolicy(new SimpleRetryPolicy(maxAttempts,
                        Map.of(IllegalArgumentException.class, false,
                                ImmediateRequeueAmqpException.class, false), true, true) {
                    @Override
                    public boolean canRetry(RetryContext context) {
                        return !EventConsumption.isDatabaseOutage(context.getLastThrowable())
                                && super.canRetry(context);
                    }
                });
            }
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

    /** A durable queue whose rejected messages go to {@code <name>.dlq} through the DLX. */
    public static Queue durableWithDeadLetter(String name, String dlx) {
        return QueueBuilder.durable(name)
                .withArgument("x-dead-letter-exchange", dlx)
                .withArgument("x-dead-letter-routing-key", name + ".dlq")
                .build();
    }

    public static Queue deadLetterQueue(String name) {
        return QueueBuilder.durable(name + ".dlq").build();
    }
}
