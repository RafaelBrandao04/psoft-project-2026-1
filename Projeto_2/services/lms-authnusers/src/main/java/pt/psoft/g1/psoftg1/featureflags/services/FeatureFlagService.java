package pt.psoft.g1.psoftg1.featureflags.services;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlag;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlagEvaluation;
import pt.psoft.g1.psoftg1.featureflags.model.RolloutBucket;
import pt.psoft.g1.psoftg1.featureflags.repositories.FeatureFlagRepository;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Shared-state feature-flag service backed by PostgreSQL with a short-TTL local cache
 * and best-effort RabbitMQ fanout invalidation across replicas.
 */
@Service
public class FeatureFlagService {

    public static final String ENHANCED_ACCOUNT_PROFILE = "enhanced-account-profile";

    private static final Logger log = LoggerFactory.getLogger(FeatureFlagService.class);

    private final FeatureFlagRepository repository;
    private final FeatureFlagProperties properties;
    private final RabbitTemplate rabbitTemplate;
    private final MeterRegistry meterRegistry;
    private final String servedBy;

    private final ConcurrentHashMap<String, CachedEntry> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> percentageGauges = new ConcurrentHashMap<>();

    public FeatureFlagService(
            final FeatureFlagRepository repository,
            final FeatureFlagProperties properties,
            final RabbitTemplate rabbitTemplate,
            final MeterRegistry meterRegistry) {
        this.repository = repository;
        this.properties = properties;
        this.rabbitTemplate = rabbitTemplate;
        this.meterRegistry = meterRegistry;
        this.servedBy = resolveReplicaId();
    }

    public String getServedBy() {
        return servedBy;
    }

    public FeatureFlagEvaluation evaluate(final String flagKey, final String subjectKey) {
        final Optional<FeatureFlag> flagOpt = findCached(flagKey);
        final FeatureFlagEvaluation evaluation;
        if (flagOpt.isPresent()) {
            final FeatureFlag flag = flagOpt.get();
            evaluation = flag.evaluateFor(subjectKey);
            updatePercentageGauge(flagKey, flag.isEnabled() ? flag.getRolloutPercentage() : 0);
        } else {
            final int bucket = RolloutBucket.compute(flagKey, subjectKey);
            evaluation = new FeatureFlagEvaluation(flagKey, false, bucket, 0, false);
            updatePercentageGauge(flagKey, 0);
        }

        Counter.builder("feature_flag_evaluations_total")
                .description("Total number of feature flag evaluations")
                .tag("flag", flagKey)
                .tag("outcome", evaluation.active() ? "on" : "off")
                .register(meterRegistry)
                .increment();

        return evaluation;
    }

    /**
     * Read-only diagnostic preview for administrative queries. Throws {@link NotFoundException}
     * if {@code flagKey} does not exist and does not record production evaluation metrics.
     */
    @Transactional(readOnly = true)
    public FeatureFlagEvaluation previewEvaluation(final String flagKey, final String subjectKey) {
        return getFlag(flagKey).evaluateFor(subjectKey);
    }

    @Transactional(readOnly = true)
    public List<FeatureFlag> listFlags() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "flagKey"));
    }

    @Transactional(readOnly = true)
    public FeatureFlag getFlag(final String flagKey) {
        return repository.findById(flagKey)
                .orElseThrow(() -> new NotFoundException(FeatureFlag.class, flagKey));
    }

    @Transactional
    public FeatureFlag updateFlag(
            final String flagKey,
            final boolean enabled,
            final int rolloutPercentage,
            final String updatedBy,
            final String reason) {
        final FeatureFlag flag = repository.findById(flagKey)
                .orElseThrow(() -> new NotFoundException(FeatureFlag.class, flagKey));

        final boolean previousEnabled = flag.isEnabled();
        final int previousPercentage = flag.getRolloutPercentage();

        flag.updateRollout(enabled, rolloutPercentage, updatedBy, reason);
        final FeatureFlag saved = repository.saveAndFlush(flag);

        // Publish cache/gauge/fanout updates only after DB commit so other replicas never reload stale pre-commit rows.
        afterCommitOrNow(() -> {
            putCache(saved);
            updatePercentageGauge(flagKey, saved.isEnabled() ? saved.getRolloutPercentage() : 0);
            broadcastInvalidation(flagKey);
        });

        log.info(
                "feature_flag_updated flag={} prevEnabled={} prevPct={} newEnabled={} newPct={} actor={} reason={} servedBy={}",
                flagKey,
                previousEnabled,
                previousPercentage,
                saved.isEnabled(),
                saved.getRolloutPercentage(),
                saved.getUpdatedBy(),
                saved.getLastChangeReason(),
                servedBy);

        return saved;
    }

    public void evictCache(final String flagKey) {
        if (flagKey == null || flagKey.isBlank()) {
            cache.clear();
            log.debug("feature_flag_cache_cleared servedBy={}", servedBy);
            return;
        }
        cache.remove(flagKey);
        log.debug("feature_flag_cache_evicted flag={} servedBy={}", flagKey, servedBy);
    }

    /** Safe when several replicas start at the same time: only one creates the flag, the others keep it as it is. */
    @Transactional
    public void ensureDefaultFlags() {
        final FeatureFlag initial = FeatureFlag.create(
                ENHANCED_ACCOUNT_PROFILE,
                properties.isDefaultEnhancedProfileEnabled(),
                properties.getDefaultEnhancedProfilePercentage(),
                "Enriches GET /api/users/me with profileVersion=v2 and accountSummary metadata",
                "system-init",
                "initial-deployment-dark-0pct");
        if (repository.insertIfAbsent(initial) == 0) {
            log.debug("feature_flag_seed_skipped flag={} already exists", ENHANCED_ACCOUNT_PROFILE);
            return;
        }
        afterCommitOrNow(() -> updatePercentageGauge(
                ENHANCED_ACCOUNT_PROFILE, initial.isEnabled() ? initial.getRolloutPercentage() : 0));
        log.info(
                "feature_flag_seeded flag={} enabled={} pct={} servedBy={}",
                initial.getFlagKey(),
                initial.isEnabled(),
                initial.getRolloutPercentage(),
                servedBy);
    }

    private Optional<FeatureFlag> findCached(final String flagKey) {
        final long now = System.nanoTime();
        final CachedEntry existing = cache.get(flagKey);
        if (existing != null && now < existing.expiresAtNanos()) {
            return Optional.ofNullable(existing.flag());
        }

        final Optional<FeatureFlag> loaded = repository.findById(flagKey);
        final long ttlNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(0L, properties.getCacheTtlMs()));
        if (ttlNanos > 0L) {
            cache.put(flagKey, new CachedEntry(loaded.orElse(null), now + ttlNanos));
        }
        return loaded;
    }

    private void putCache(final FeatureFlag flag) {
        final long ttlNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(0L, properties.getCacheTtlMs()));
        if (ttlNanos > 0L) {
            cache.put(flag.getFlagKey(), new CachedEntry(flag, System.nanoTime() + ttlNanos));
        } else {
            cache.remove(flag.getFlagKey());
        }
    }

    private void updatePercentageGauge(final String flagKey, final int effectivePercentage) {
        final AtomicInteger holder = percentageGauges.computeIfAbsent(flagKey, key -> {
            final AtomicInteger value = new AtomicInteger(effectivePercentage);
            Gauge.builder("feature_flag_rollout_percentage", value, AtomicInteger::get)
                    .description("Effective rollout percentage (0..100, or 0 when kill switch disables flag)")
                    .tag("flag", key)
                    .register(meterRegistry);
            return value;
        });
        holder.set(effectivePercentage);
    }

    private void broadcastInvalidation(final String flagKey) {
        final String exchange = properties.getInvalidationExchange();
        if (exchange == null || exchange.isBlank()) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, "", flagKey);
        } catch (RuntimeException ex) {
            log.warn(
                    "feature_flag_invalidation_broadcast_failed flag={} exchange={} error={} (replicas will converge via cache TTL {}ms)",
                    flagKey,
                    exchange,
                    ex.getMessage(),
                    properties.getCacheTtlMs());
        }
    }

    private static String resolveReplicaId() {
        final String hostnameEnv = System.getenv("HOSTNAME");
        if (hostnameEnv != null && !hostnameEnv.isBlank()) {
            return hostnameEnv.trim();
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "lms-authnusers";
        }
    }

    private void afterCommitOrNow(final Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private record CachedEntry(FeatureFlag flag, long expiresAtNanos) {
    }
}
