package pt.psoft.g1.psoftg1.featureflags.services;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "lms.feature-flags")
public class FeatureFlagProperties {

    private long cacheTtlMs = 500L;
    private String invalidationExchange = "lms.feature-flags.fanout";
    private boolean defaultEnhancedProfileEnabled = true;
    private int defaultEnhancedProfilePercentage = 0;
}
