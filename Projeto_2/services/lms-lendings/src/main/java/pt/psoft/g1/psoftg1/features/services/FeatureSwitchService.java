package pt.psoft.g1.psoftg1.features.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.features.model.Exposure;
import pt.psoft.g1.psoftg1.features.model.FeatureChange;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;
import pt.psoft.g1.psoftg1.features.repositories.FeatureChangeRepository;
import pt.psoft.g1.psoftg1.features.repositories.FeatureSwitchRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Features that change at runtime, without a deployment. The state is read from the database in every use, with no
 * cache: once a change is committed, no replica starts another request with the old state. It costs one read by primary
 * key, and only in the requests of the feature.
 */
@Service
@RequiredArgsConstructor
public class FeatureSwitchService {

    private static final Logger log = LoggerFactory.getLogger(FeatureSwitchService.class);

    private final FeatureSwitchRepository repository;
    private final FeatureChangeRepository changes;
    private final FeatureProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public FeatureSwitch get(String feature) {
        FeatureProperties.Initial initial = properties.getFeatures().get(feature);
        if (initial == null) {
            throw new NotFoundException("Feature not found: " + feature);
        }
        return repository.findById(feature)
                .orElseGet(() -> new FeatureSwitch(feature, initial.isEnabled(), initial.getExposure()));
    }

    /** @param expectedRevision the change is refused (409) if the feature is not in this revision; null accepts any */
    @Transactional
    public FeatureSwitch change(String feature, Boolean enabled, Exposure exposure, Long expectedRevision,
            String changedBy, String reason) {
        FeatureSwitch state = get(feature);
        if (expectedRevision != null && expectedRevision != state.getRevision()) {
            throw new ConflictException("Feature " + feature + " is in revision " + state.getRevision()
                    + " and not " + expectedRevision);
        }
        String before = describe(state);
        state.change(enabled, exposure, changedBy, reason, Instant.now(clock));
        FeatureSwitch saved = repository.saveAndFlush(state);
        changes.save(new FeatureChange(saved));
        log.warn("feature_changed feature={} before=[{}] after=[{}]", feature, before, describe(saved));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<FeatureChange> history(String feature) {
        get(feature);
        return changes.findByFeatureOrderByRevisionAsc(feature);
    }

    private static String describe(FeatureSwitch state) {
        return "revision=" + state.getRevision() + " enabled=" + state.isEnabled() + " exposure=" + state.getExposure();
    }
}
