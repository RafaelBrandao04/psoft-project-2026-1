package pt.psoft.g1.psoftg1.configuration;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.policy.SimpleRetryPolicy;

/**
 * Durable queue + Dead-Letter Queue for the Saga replies consumed by lms-books (TM-04).
 * Topic exchange and DLX are declared with the same names and arguments as in lms-readers, so either service can
 * start first.
 */
@Configuration
@RequiredArgsConstructor
public class RabbitmqConfig {

    private final RabbitmqProperties props;

    /** A malformed event cannot be fixed by retrying: it goes straight to the DLQ. */
    @Bean
    public RabbitRetryTemplateCustomizer listenerRetryCustomizer(RabbitProperties rabbitProperties) {
        int maxAttempts = rabbitProperties.getListener().getSimple().getRetry().getMaxAttempts();
        return (target, retryTemplate) -> {
            if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
                retryTemplate.setRetryPolicy(new SimpleRetryPolicy(maxAttempts,
                        Map.of(IllegalArgumentException.class, false), true, true));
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

    @Bean
    public Queue booksSagasQueue() {
        return QueueBuilder.durable(props.getQueues().getSagas())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getSagas() + ".dlq")
                .build();
    }

    @Bean
    public Queue booksSagasDlq() {
        return QueueBuilder.durable(props.getQueues().getSagas() + ".dlq").build();
    }

    @Bean
    public Binding bindGenreConsolidationReadersUpdated(TopicExchange lmsEventsExchange, Queue booksSagasQueue) {
        return BindingBuilder.bind(booksSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getGenreConsolidationReadersUpdated());
    }

    @Bean
    public Binding bindGenreConsolidationReadersFailed(TopicExchange lmsEventsExchange, Queue booksSagasQueue) {
        return BindingBuilder.bind(booksSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getGenreConsolidationReadersFailed());
    }

    @Bean
    public Binding bindBooksSagasDlq(DirectExchange lmsDeadLetterExchange, Queue booksSagasDlq) {
        return BindingBuilder.bind(booksSagasDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getSagas() + ".dlq");
    }
}
