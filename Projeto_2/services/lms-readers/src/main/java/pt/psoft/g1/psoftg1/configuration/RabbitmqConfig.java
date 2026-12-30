package pt.psoft.g1.psoftg1.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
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

import java.util.Map;

/**
 * Durable RabbitMQ queues + Dead-Letter Queues (DLQ) for lms-readers (TM-04 / ISSUE-04).
 * Replaces non-durable AnonymousQueue from legacy starter code.
 * The names in use are listed in domain-events-catalog.md, section 2.1 (the same in the four services).
 */
@Configuration
@RequiredArgsConstructor
public class RabbitmqConfig {

    private final RabbitmqProperties props;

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

    // --- Durable queues with DLX routing ---

    @Bean
    public Queue readersLendingsQueue() {
        return QueueBuilder.durable(props.getQueues().getLendings())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getLendings() + ".dlq")
                .build();
    }

    @Bean
    public Queue readersLendingsDlq() {
        return QueueBuilder.durable(props.getQueues().getLendings() + ".dlq").build();
    }

    @Bean
    public Queue readersUsersQueue() {
        return QueueBuilder.durable(props.getQueues().getUsers())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getUsers() + ".dlq")
                .build();
    }

    @Bean
    public Queue readersUsersDlq() {
        return QueueBuilder.durable(props.getQueues().getUsers() + ".dlq").build();
    }

    @Bean
    public Queue readersGenresQueue() {
        return QueueBuilder.durable(props.getQueues().getGenres())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getGenres() + ".dlq")
                .build();
    }

    @Bean
    public Queue readersGenresDlq() {
        return QueueBuilder.durable(props.getQueues().getGenres() + ".dlq").build();
    }

    @Bean
    public Queue readersSagasQueue() {
        return QueueBuilder.durable(props.getQueues().getSagas())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getSagas() + ".dlq")
                .build();
    }

    @Bean
    public Queue readersSagasDlq() {
        return QueueBuilder.durable(props.getQueues().getSagas() + ".dlq").build();
    }

    @Bean
    public Queue readersSnapshotsQueue() {
        return QueueBuilder.durable(props.getQueues().getSnapshots())
                .withArgument("x-dead-letter-exchange", props.getDlx())
                .withArgument("x-dead-letter-routing-key", props.getQueues().getSnapshots() + ".dlq")
                .build();
    }

    @Bean
    public Queue readersSnapshotsDlq() {
        return QueueBuilder.durable(props.getQueues().getSnapshots() + ".dlq").build();
    }

    // --- Bindings ---

    @Bean
    public Binding bindLendingCreated(TopicExchange lmsEventsExchange, Queue readersLendingsQueue) {
        return BindingBuilder.bind(readersLendingsQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getLendingCreated());
    }

    @Bean
    public Binding bindLendingRenewed(TopicExchange lmsEventsExchange, Queue readersLendingsQueue) {
        return BindingBuilder.bind(readersLendingsQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getLendingRenewed());
    }

    @Bean
    public Binding bindLendingReturned(TopicExchange lmsEventsExchange, Queue readersLendingsQueue) {
        return BindingBuilder.bind(readersLendingsQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getLendingReturned());
    }

    @Bean
    public Binding bindLendingOverdue(TopicExchange lmsEventsExchange, Queue readersLendingsQueue) {
        return BindingBuilder.bind(readersLendingsQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getLendingOverdue());
    }

    @Bean
    public Binding bindUserUpdated(TopicExchange lmsEventsExchange, Queue readersUsersQueue) {
        return BindingBuilder.bind(readersUsersQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getUserUpdated());
    }

    @Bean
    public Binding bindGenreConsolidationRequested(TopicExchange lmsEventsExchange, Queue readersGenresQueue) {
        return BindingBuilder.bind(readersGenresQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getGenreConsolidationRequested());
    }

    @Bean
    public Binding bindGenreConsolidationCancelled(TopicExchange lmsEventsExchange, Queue readersGenresQueue) {
        return BindingBuilder.bind(readersGenresQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getGenreConsolidationCancelled());
    }

    @Bean
    public Binding bindBookCopyLossReported(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getBookCopyLossReported());
    }

    @Bean
    public Binding bindBookCopyLossCancelled(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getBookCopyLossCancelled());
    }

    @Bean
    public Binding bindReaderLoansVerified(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getReaderLoansVerified());
    }

    @Bean
    public Binding bindReaderHasActiveLoans(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getReaderHasActiveLoans());
    }

    @Bean
    public Binding bindUserAccountDisabled(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getUserAccountDisabled());
    }

    @Bean
    public Binding bindUserAccountDisableFailed(TopicExchange lmsEventsExchange, Queue readersSagasQueue) {
        return BindingBuilder.bind(readersSagasQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getUserAccountDisableFailed());
    }

    @Bean
    public Binding bindLibrarySnapshotRequested(TopicExchange lmsEventsExchange, Queue readersSnapshotsQueue) {
        return BindingBuilder.bind(readersSnapshotsQueue).to(lmsEventsExchange)
                .with(props.getRoutingKeys().getLibrarySnapshotRequested());
    }

    // --- DLQ Bindings ---

    @Bean
    public Binding bindSnapshotsDlq(DirectExchange lmsDeadLetterExchange, Queue readersSnapshotsDlq) {
        return BindingBuilder.bind(readersSnapshotsDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getSnapshots() + ".dlq");
    }

    @Bean
    public Binding bindLendingsDlq(DirectExchange lmsDeadLetterExchange, Queue readersLendingsDlq) {
        return BindingBuilder.bind(readersLendingsDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getLendings() + ".dlq");
    }

    @Bean
    public Binding bindUsersDlq(DirectExchange lmsDeadLetterExchange, Queue readersUsersDlq) {
        return BindingBuilder.bind(readersUsersDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getUsers() + ".dlq");
    }

    @Bean
    public Binding bindGenresDlq(DirectExchange lmsDeadLetterExchange, Queue readersGenresDlq) {
        return BindingBuilder.bind(readersGenresDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getGenres() + ".dlq");
    }

    @Bean
    public Binding bindSagasDlq(DirectExchange lmsDeadLetterExchange, Queue readersSagasDlq) {
        return BindingBuilder.bind(readersSagasDlq).to(lmsDeadLetterExchange)
                .with(props.getQueues().getSagas() + ".dlq");
    }
}
