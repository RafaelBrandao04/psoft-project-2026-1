package pt.psoft.g1.psoftg1.shared.outbox;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.AmqpIOException;
import org.springframework.amqp.AmqpTimeoutException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Scheduled Transactional Outbox Relay (TM-04 / Saga Rules #7 & #10).
 * Polls PENDING rows with FOR UPDATE SKIP LOCKED and publishes them with publisher confirms.
 * Two kinds of failure are handled differently:
 * <ul>
 * <li>Message failure (e.g. broker NACK): bounded exponential backoff, then FAILED plus the counter
 * outbox_events_failed_total. There is no infinite retry of a message the broker refuses.</li>
 * <li>Broker unreachable: no event is at fault, so no attempt is consumed. The batch stops, events stay PENDING and
 * the relay tries again after an in-memory backoff. Escalation is done by OutboxHousekeeping (backlog gauges).</li>
 * </ul>
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private static final long MAX_BROKER_BACKOFF_MS = 10_000L;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final RabbitmqProperties rabbitmqProperties;
    private final TransactionTemplate transactionTemplate;
    private final boolean enabled;
    private final int batchSize;
    private final int maxRetries;
    private final long baseBackoffSeconds;
    private final long confirmTimeoutMs;
    private final Counter publishedCounter;
    private final Counter failedCounter;
    private final Counter unroutableCounter;

    private volatile long brokerBackoffMs;
    private volatile Instant brokerRetryAt = Instant.EPOCH;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            RabbitmqProperties rabbitmqProperties,
            MeterRegistry meterRegistry,
            boolean enabled,
            int batchSize,
            int maxRetries,
            long baseBackoffSeconds) {
        this(outboxEventRepository, rabbitTemplate, rabbitmqProperties, meterRegistry, null,
                enabled, batchSize, maxRetries, baseBackoffSeconds, 0L);
    }

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            RabbitmqProperties rabbitmqProperties,
            MeterRegistry meterRegistry,
            boolean enabled,
            int batchSize,
            int maxRetries,
            long baseBackoffSeconds,
            long confirmTimeoutMs) {
        this(outboxEventRepository, rabbitTemplate, rabbitmqProperties, meterRegistry, null,
                enabled, batchSize, maxRetries, baseBackoffSeconds, confirmTimeoutMs);
    }

    @Autowired
    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            RabbitmqProperties rabbitmqProperties,
            @Autowired(required = false) MeterRegistry meterRegistry,
            @Autowired(required = false) PlatformTransactionManager transactionManager,
            @Value("${outbox.relay.enabled:true}") boolean enabled,
            @Value("${outbox.relay.batch-size:25}") int batchSize,
            @Value("${outbox.relay.max-retries:5}") int maxRetries,
            @Value("${outbox.relay.base-backoff-seconds:2}") long baseBackoffSeconds,
            @Value("${outbox.relay.confirm-timeout-ms:5000}") long confirmTimeoutMs) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.rabbitmqProperties = rabbitmqProperties;
        this.transactionTemplate = transactionManager != null ? new TransactionTemplate(transactionManager) : null;
        this.enabled = enabled;
        this.batchSize = batchSize > 0 ? batchSize : 25;
        this.maxRetries = maxRetries > 0 ? maxRetries : 5;
        this.baseBackoffSeconds = baseBackoffSeconds > 0 ? baseBackoffSeconds : 2L;
        this.confirmTimeoutMs = Math.max(confirmTimeoutMs, 0L);
        if (meterRegistry != null) {
            this.publishedCounter = Counter.builder("outbox_events_published_total")
                    .description("Total domain events published by OutboxRelay")
                    .register(meterRegistry);
            this.failedCounter = Counter.builder("outbox_events_failed_total")
                    .description("Total domain events escalated to FAILED after exhausting retries")
                    .register(meterRegistry);
            this.unroutableCounter = Counter.builder("outbox_events_unroutable_total")
                    .description("Total domain events accepted by the exchange with no queue bound to their routing key")
                    .register(meterRegistry);
        } else {
            this.publishedCounter = null;
            this.failedCounter = null;
            this.unroutableCounter = null;
        }
    }

    @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:500}")
    public void scheduledRelay() {
        if (!enabled || Instant.now().isBefore(brokerRetryAt)) {
            return;
        }
        if (transactionTemplate != null) {
            transactionTemplate.executeWithoutResult(status -> relayPendingEvents());
        } else {
            relayPendingEvents();
        }
    }

    @Transactional
    public int relayPendingEvents() {
        Instant now = Instant.now();
        List<OutboxEvent> pending = outboxEventRepository.findReadyForPublishLocked(now, batchSize);
        int publishedCount = 0;

        for (OutboxEvent event : pending) {
            try {
                publishToBroker(event);
                event.markPublished(Instant.now());
                outboxEventRepository.save(event);
                publishedCount++;
                brokerBackoffMs = 0;
                if (publishedCounter != null) {
                    publishedCounter.increment();
                }
            } catch (AmqpConnectException | AmqpIOException | AmqpTimeoutException ex) {
                postponeUntilBrokerReturns(ex);
                break;
            } catch (RuntimeException ex) {
                boolean escalated = event.recordFailure(ex.getMessage(), maxRetries, baseBackoffSeconds, Instant.now());
                outboxEventRepository.save(event);
                if (escalated) {
                    if (failedCounter != null) {
                        failedCounter.increment();
                    }
                    log.error("[OUTBOX-RELAY] Event '{}' ({}) reached max retries ({}) and was escalated to FAILED: {}",
                            event.getId(), event.getEventType(), maxRetries, ex.getMessage());
                } else {
                    log.warn("[OUTBOX-RELAY] Transient failure publishing event '{}' ({}), retry {}/{}, next attempt at {}: {}",
                            event.getId(), event.getEventType(), event.getRetryCount(), maxRetries,
                            event.getNextAttemptAt(), ex.getMessage());
                }
            }
        }
        return publishedCount;
    }

    private void postponeUntilBrokerReturns(RuntimeException cause) {
        brokerBackoffMs = brokerBackoffMs == 0 ? 1_000L : Math.min(brokerBackoffMs * 2, MAX_BROKER_BACKOFF_MS);
        brokerRetryAt = Instant.now().plusMillis(brokerBackoffMs);
        log.warn("[OUTBOX-RELAY] RabbitMQ unreachable, events stay PENDING. Next attempt in {} ms: {}",
                brokerBackoffMs, cause.getMessage());
    }

    private void publishToBroker(OutboxEvent event) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding(StandardCharsets.UTF_8.name());
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(event.getId().toString());
        properties.setType(event.getEventType());
        if (event.getCorrelationId() != null) {
            properties.setCorrelationId(event.getCorrelationId().toString());
        }
        Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), properties);
        CorrelationData correlationData = new CorrelationData(event.getId().toString());
        rabbitTemplate.send(rabbitmqProperties.getExchange(), event.getRoutingKey(), message, correlationData);

        if (confirmTimeoutMs > 0) {
            awaitBrokerConfirm(event, correlationData);
        }
    }

    private void awaitBrokerConfirm(OutboxEvent event, CorrelationData correlationData) {
        try {
            CorrelationData.Confirm confirm = correlationData.getFuture()
                    .get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (confirm == null || !confirm.isAck()) {
                String reason = confirm != null ? confirm.getReason() : "null confirm";
                throw new IllegalStateException("RabbitMQ NACK for event " + event.getId() + ": " + reason);
            }
            if (correlationData.getReturned() != null) {
                log.info("[OUTBOX-RELAY] No queue is bound to '{}': event '{}' ({}) has no consumer yet",
                        event.getRoutingKey(), event.getId(), event.getEventType());
                if (unroutableCounter != null) {
                    unroutableCounter.increment();
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted awaiting RabbitMQ confirm for event " + event.getId(), ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new AmqpTimeoutException("No RabbitMQ confirm for event " + event.getId(), ex);
        }
    }
}
