package pt.psoft.g1.psoftg1.features.services;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import pt.psoft.g1.psoftg1.features.model.Exposure;

import java.util.HashMap;
import java.util.Map;

/**
 * State of each feature before anyone changes it at runtime ({@code lms.features.<feature>.*}). A feature that is not
 * here does not exist.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "lms")
public class FeatureProperties {

    private Map<String, Initial> features = new HashMap<>();

    @Data
    public static class Initial {
        private boolean enabled;
        private Exposure exposure = Exposure.DARK;
    }
}
