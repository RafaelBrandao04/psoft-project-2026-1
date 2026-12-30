package pt.psoft.g1.psoftg1.featureflags.services;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Receives fanout cache-invalidation signals so every replica evicts its local cache immediately
 * after any replica updates a feature flag.
 */
@Component
@RequiredArgsConstructor
public class FeatureFlagInvalidationListener {

    public static final String LISTENER_ID = "feature-flags-invalidation";

    private final FeatureFlagService featureFlagService;

    @RabbitListener(id = LISTENER_ID, queues = "#{featureFlagsInvalidationQueue.name}")
    public void onFlagUpdated(final String flagKey) {
        featureFlagService.evictCache(flagKey);
    }
}
