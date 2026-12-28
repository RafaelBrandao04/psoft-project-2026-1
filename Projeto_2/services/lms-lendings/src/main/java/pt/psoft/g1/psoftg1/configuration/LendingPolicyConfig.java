package pt.psoft.g1.psoftg1.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.AdaptiveLendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicyResolver;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.StandardLendingPolicy;

import java.time.Clock;

/**
 * Builds the lending policies from {@link LendingPolicyProperties} at startup (setup time, section 5). The policy classes
 * do not know Spring, so their rules are tested as plain classes.
 */
@Configuration
public class LendingPolicyConfig {

    private static final Logger log = LoggerFactory.getLogger(LendingPolicyConfig.class);

    @Bean
    public LendingPolicyResolver lendingPolicyResolver(LendingPolicyProperties properties) {
        LendingPolicyProperties.Standard s = properties.getStandard();
        LendingPolicyProperties.Adaptive a = properties.getAdaptive();
        LendingPolicyProperties.Selection sel = properties.getSelection();
        StandardLendingPolicy standard = new StandardLendingPolicy(s.getMaxSimultaneousLendings(),
                s.getDurationInDays(), s.getMaxRenewals(), s.getRenewalPeriodInDays(), s.getFineValuePerDayInCents());
        AdaptiveLendingPolicy adaptive = new AdaptiveLendingPolicy(a.getMaxActiveLendings(), a.getFirstThreshold(),
                a.getSecondThreshold(), a.getLongPeriod(), a.getStandardPeriod(), a.getShortPeriod(),
                a.getMaxRenewals(), a.getFineValuePerDayInCents());
        LendingPolicyResolver resolver = new LendingPolicyResolver(standard, adaptive, sel.getHistoryPeriod(),
                sel.getMinCompletedLendings(), sel.getMinOnTimeRatio());
        log.info("Lending policies configured at setup time: {} | {} | selection(history={} months, minCompleted={}, "
                + "minOnTimeRatio={}%)", standard.describe(), adaptive.describe(), sel.getHistoryPeriod(),
                sel.getMinCompletedLendings(), sel.getMinOnTimeRatio());
        return resolver;
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
