package pt.psoft.g1.psoftg1.featureflags.services;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds default feature flags on startup regardless of active Spring profile (no {@code bootstrap} restriction),
 * starting in dark state (0% exposure).
 */
@Component
@RequiredArgsConstructor
public class FeatureFlagInitializer implements ApplicationRunner {

    private final FeatureFlagService featureFlagService;

    @Override
    public void run(final ApplicationArguments args) {
        featureFlagService.ensureDefaultFlags();
    }
}
