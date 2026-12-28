package pt.psoft.g1.psoftg1.featurerelease.services;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;
import pt.psoft.g1.psoftg1.featurerelease.repositories.FeatureReleaseRepository;
import pt.psoft.g1.psoftg1.shared.events.CatalogEventPublisher;
import pt.psoft.g1.psoftg1.shared.release.ExposureDecision;
import pt.psoft.g1.psoftg1.shared.release.Features;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

/**
 * Changes the release of a feature on the command side and publishes the new state in the same transaction (Outbox):
 * the query replicas apply it and change who sees the feature, with no new deployment.
 */
@Service
public class FeatureReleaseService {

    private static final Logger log = LoggerFactory.getLogger(FeatureReleaseService.class);

    private final FeatureReleaseRepository repository;
    private final CatalogEventPublisher eventPublisher;
    private final Clock clock;

    @Autowired
    public FeatureReleaseService(FeatureReleaseRepository repository, CatalogEventPublisher eventPublisher) {
        this(repository, eventPublisher, Clock.systemUTC());
    }

    FeatureReleaseService(FeatureReleaseRepository repository, CatalogEventPublisher eventPublisher, Clock clock) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public record Change(ReleaseStage stage, List<String> internalUsers, List<String> betaUsers, String reason) {
    }

    @Transactional
    public FeatureRelease change(String feature, Change change, String by) {
        requireKnown(feature);
        if (change == null || change.stage() == null) {
            throw new IllegalArgumentException("The stage is mandatory (OFF, INTERNAL, BETA or GENERAL)");
        }
        Instant now = clock.instant();
        FeatureRelease release = repository.findByFeature(feature).orElseGet(() -> FeatureRelease.off(feature, now));
        ReleaseStage previous = release.getStage();
        release.change(change.stage(), change.internalUsers(), change.betaUsers(), by, change.reason(), now);
        FeatureRelease saved = repository.save(release);
        eventPublisher.featureReleaseChanged(saved);
        log.info("[BOOKS] Release of '{}' {} -> {} by {} ({} internal, {} beta users): {}", feature, previous,
                saved.getStage(), by, saved.getInternalUsers().size(), saved.getBetaUsers().size(),
                change.reason());
        return saved;
    }

    /** The decision for a user, from the state of the command side (strongly consistent). */
    @Transactional(readOnly = true)
    public ExposureDecision decide(String feature, String user) {
        requireKnown(feature);
        return repository.findByFeature(feature).map(release -> release.decide(user))
                .orElseGet(() -> ExposureDecision.of(feature, user, ReleaseStage.OFF, List.of(), List.of(), null));
    }

    @Transactional(readOnly = true)
    public List<FeatureRelease> findAll() {
        return repository.findAllByOrderByFeature();
    }

    private static void requireKnown(String feature) {
        if (!Features.KNOWN.contains(feature)) {
            throw new NotFoundException("Unknown feature: " + feature);
        }
    }
}
