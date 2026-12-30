package pt.psoft.g1.psoftg1.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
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
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagProperties;

import java.util.Map;

/**
 * Durable RabbitMQ queues + DLQ for lms-authnusers (TM-04 / ISSUE-04 & ISSUE-08).
 * The names in use are listed in domain-events-catalog.md, section 2.1 (the same in the four services).
 */
@Configuration
@RequiredArgsConstructor
public class RabbitmqConfig {

    private final RabbitmqProperties props;
    private final FeatureFlagProperties featureFlagProperties;

    /**
     * Retrying cannot fix a malformed event, so it goes straight to the DLQ instead of holding the queue.
     * A database that is down is not repeated either (eventRecoverer). Every other error keeps the configured
     * attempts and backoff.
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

    /** After the last attempt the event goes to the DLQ, unless what failed was the database: then it waits. */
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
    public Queue usersSagasQueue() {
        return QueueBuilder.durable(props.getQueues().getSagas())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getSagas() + ".dlq")
                .build();
    }

    @Bean
    public Queue usersSagasDlq() {
        return QueueBuilder.durable(props.getQueues().getSagas() + ".dlq").build();
    }

    @Bean
    public Binding bindReaderLoansVerified(TopicExchange lmsEventsExchange, Queue usersSagasQueue) {
        return BindingBuilder.bind(usersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getReaderLoansVerified());
    }

    @Bean
    public Binding bindReaderClosureCancelled(TopicExchange lmsEventsExchange, Queue usersSagasQueue) {
        return BindingBuilder.bind(usersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getReaderClosureCancelled());
    }

    @Bean
    public Binding bindUsersSagasDlq(DirectExchange lmsDeadLetterExchange, Queue usersSagasDlq) {
        return BindingBuilder.bind(usersSagasDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getSagas() + ".dlq");
    }

    @Bean
    public FanoutExchange featureFlagsFanoutExchange() {
        return new FanoutExchange(featureFlagProperties.getInvalidationExchange(), true, false);
    }

    @Bean
    public Queue featureFlagsInvalidationQueue() {
        return new AnonymousQueue();
    }

    @Bean
    public Binding bindFeatureFlagsInvalidation(
            FanoutExchange featureFlagsFanoutExchange,
            Queue featureFlagsInvalidationQueue) {
        return BindingBuilder.bind(featureFlagsInvalidationQueue).to(featureFlagsFanoutExchange);
    }
}
