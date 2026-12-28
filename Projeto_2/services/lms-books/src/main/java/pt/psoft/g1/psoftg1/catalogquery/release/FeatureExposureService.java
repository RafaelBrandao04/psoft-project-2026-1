package pt.psoft.g1.psoftg1.catalogquery.release;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import io.micrometer.core.instrument.MeterRegistry;
import pt.psoft.g1.psoftg1.catalogquery.model.FeatureReleaseDocument;
import pt.psoft.g1.psoftg1.shared.release.ExposureDecision;
import pt.psoft.g1.psoftg1.shared.release.Features;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

/**
 * Decides, per request, whether the user sees a feature (ISSUE-22 / #51), from the release projected in the read
 * model. The release is cached for {@code lms.features.cache-ttl} (2 s): a change reaches every replica within the
 * propagation of the event plus that time. When MongoDB fails the last known release is used; with none, the error
 * goes up (503), so an outage never turns into exposing a feature.
 * <p>
 * Every decision is counted ({@code lms_feature_decisions_total{feature,cohort,decision}}), which is how the
 * campaigns check exclusion on the server: no "exposed" for a cohort outside the stage.
 */
@Service
public class FeatureExposureService {

    private static final Logger log = LoggerFactory.getLogger(FeatureExposureService.class);

    private final MongoTemplate mongo;
    private final MeterRegistry meterRegistry;
    private final Duration cacheTtl;
    private final Clock clock;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    private record Cached(Optional<FeatureReleaseDocument> release, Instant loadedAt) {
    }

    @Autowired
    public FeatureExposureService(MongoTemplate mongo, MeterRegistry meterRegistry,
            @Value("${lms.features.cache-ttl:PT2S}") Duration cacheTtl) {
        this(mongo, meterRegistry, cacheTtl, Clock.systemUTC());
    }

    FeatureExposureService(MongoTemplate mongo, MeterRegistry meterRegistry, Duration cacheTtl, Clock clock) {
        this.mongo = mongo;
        this.meterRegistry = meterRegistry;
        this.cacheTtl = cacheTtl;
        this.clock = clock;
    }

    public ExposureDecision decide(String feature, Authentication authentication) {
        Optional<FeatureReleaseDocument> release = release(feature);
        ExposureDecision decision = release
                .map(r -> ExposureDecision.of(feature, Features.userOf(authentication), stageOf(r),
                        r.getInternalUsers(), r.getBetaUsers(), r.getVersion()))
                .orElseGet(() -> ExposureDecision.of(feature, Features.userOf(authentication), ReleaseStage.OFF,
                        List.of(), List.of(), null));
        meterRegistry.counter("lms.feature.decisions", "feature", feature, "cohort", decision.cohort().label(),
                "decision", decision.decisionLabel()).increment();
        return decision;
    }

    /** The release as this replica sees it now (through the cache). Empty when never released. */
    public Optional<FeatureReleaseDocument> release(String feature) {
        Instant now = clock.instant();
        Cached cached = cache.get(feature);
        if (cached != null && cached.loadedAt().plus(cacheTtl).isAfter(now)) {
            return cached.release();
        }
        try {
            Optional<FeatureReleaseDocument> loaded = Optional
                    .ofNullable(mongo.findById(feature, FeatureReleaseDocument.class));
            cache.put(feature, new Cached(loaded, now));
            return loaded;
        } catch (DataAccessException ex) {
            if (cached != null) {
                log.warn("[BOOKS-QUERY] Release of '{}' not readable ({}): using the one loaded at {}", feature,
                        ex.getMessage(), cached.loadedAt());
                return cached.release();
            }
            throw ex;
        }
    }

    private static ReleaseStage stageOf(FeatureReleaseDocument release) {
        try {
            return release.getStage() == null ? ReleaseStage.OFF : ReleaseStage.valueOf(release.getStage());
        } catch (IllegalArgumentException unknownStage) {
            // A stage this version does not know (a newer producer): show the feature to nobody
            return ReleaseStage.OFF;
        }
    }
}
