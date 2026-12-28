package pt.psoft.g1.psoftg1.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Quantitative parameters of the Lending Policies Specification v1.0, configured outside the code at setup time
 * (section 5). Same property names as the P1 monolith ({@code lending.policies.*}), so the P1 configuration carries
 * over unchanged. The constraints of sections 2, 3.5 and 4.2 are checked when the policies are built: an invalid value
 * stops the service at startup instead of producing wrong lendings (section 5.3).
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "lending.policies")
public class LendingPolicyProperties {

    private Standard standard = new Standard();
    private Adaptive adaptive = new Adaptive();
    private Selection selection = new Selection();

    /** Section 2 (fineValuePerDayInCents is the fine of P1, not part of the specification). */
    @Data
    public static class Standard {
        private int maxSimultaneousLendings = 3;
        private int durationInDays = 15;
        private int maxRenewals = 2;
        private int renewalPeriodInDays = 15;
        private int fineValuePerDayInCents = 200;
    }

    /** Section 3 (maxRenewals and renewalPeriod are not in the specification; kept from P1). */
    @Data
    public static class Adaptive {
        private int maxActiveLendings = 5;
        private int firstThreshold = 1;
        private int secondThreshold = 2;
        private int longPeriod = 30;
        private int standardPeriod = 15;
        private int shortPeriod = 7;
        private int maxRenewals = 2;
        private int fineValuePerDayInCents = 200;
    }

    /** Section 4.2. */
    @Data
    public static class Selection {
        private int historyPeriod = 6;
        private int minCompletedLendings = 3;
        private double minOnTimeRatio = 80.0;
    }
}
