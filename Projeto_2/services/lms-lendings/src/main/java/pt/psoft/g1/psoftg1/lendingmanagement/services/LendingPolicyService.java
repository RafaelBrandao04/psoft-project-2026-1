package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingPolicySetting;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.AdaptiveLendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.DynamicLendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.LendingPolicyResolver;
import pt.psoft.g1.psoftg1.lendingmanagement.policies.StandardLendingPolicy;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingPolicySettingRepository;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The lending policies in force: the ones configured at setup time (section 5) with what the librarians changed since.
 * The changes are read from the database for each lending and renewal, so every replica applies a change from the next
 * request on, with no cache to invalidate (the table has a handful of rows).
 */
@Service
@RequiredArgsConstructor
public class LendingPolicyService {

    private static final Logger log = LoggerFactory.getLogger(LendingPolicyService.class);

    private final LendingPolicyResolver configured;
    private final LendingPolicySettingRepository repository;

    @Transactional(readOnly = true)
    public LendingPolicyResolver current() {
        Map<String, LendingPolicySetting> settings = repository.findAll().stream()
                .collect(Collectors.toMap(LendingPolicySetting::getKey, Function.identity()));
        StandardLendingPolicy standard = changed(configured.standard(), settings.remove(StandardLendingPolicy.NAME),
                (policy, s) -> policy.with(s.getDurationInDays(), s.getMaxActiveLendings(),
                        s.getFineValuePerDayInCents()));
        AdaptiveLendingPolicy adaptive = changed(configured.adaptive(), settings.remove(AdaptiveLendingPolicy.NAME),
                (policy, s) -> policy.with(s.getDurationInDays(), s.getMaxActiveLendings(),
                        s.getFineValuePerDayInCents()));
        return configured.with(standard, adaptive,
                settings.values().stream().map(LendingPolicyService::dynamic).toList());
    }

    @Transactional(readOnly = true)
    public LendingPolicy get(String name) {
        String key = LendingPolicySetting.keyOf(name);
        return current().policies().stream()
                .filter(policy -> LendingPolicySetting.keyOf(policy.getName()).equals(key))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Lending policy not found: " + name));
    }

    /** Null keeps the current value (P1). Refused with the same constraints as the setup-time configuration. */
    @Transactional
    public LendingPolicy update(String name, int durationInDays, Integer maxActiveLendings, Integer fineInCents) {
        LendingPolicy policy = get(name);
        LendingPolicySetting setting = repository.findById(LendingPolicySetting.keyOf(name))
                .orElseGet(() -> new LendingPolicySetting(policy.getName(), null, policy.getPriority()));
        setting.changeParameters(durationInDays,
                maxActiveLendings != null ? maxActiveLendings : policy.getMaxActiveLendings(),
                fineInCents != null ? fineInCents : policy.getFineValuePerDayInCents());
        LendingPolicy updated = policyWith(setting);
        repository.saveAndFlush(setting);
        log.info("Lending policy changed: {}", updated.describe());
        return updated;
    }

    /** A dynamic policy with the same name is replaced (P1); the two of the specification cannot be. */
    @Transactional
    public LendingPolicy define(LendingPolicySetting setting) {
        refuseSpecified(setting.getKey());
        LendingPolicy policy = policyWith(setting);
        repository.saveAndFlush(setting);
        log.info("Dynamic lending policy {} defined", setting.getName());
        return policy;
    }

    /**
     * Removes a dynamic policy, or what was changed in one of the specification, which returns to the values configured
     * at setup time: without this, a new configuration would never apply to a policy changed once.
     */
    @Transactional
    public void remove(String name) {
        String key = LendingPolicySetting.keyOf(name);
        if (!repository.existsById(key)) {
            refuseSpecified(key);
            throw new NotFoundException("Lending policy not found: " + name);
        }
        repository.deleteById(key);
        log.info("Lending policy {} removed or returned to its setup-time values", key);
    }

    private static void refuseSpecified(String key) {
        if (isSpecified(key)) {
            throw new ConflictException("The " + key + " policy is part of the specification: it cannot be replaced or removed");
        }
    }

    private static boolean isSpecified(String key) {
        return StandardLendingPolicy.NAME.equals(key) || AdaptiveLendingPolicy.NAME.equals(key);
    }

    /** The policy that results from the change; refuses invalid values (400) before anything is saved. */
    private LendingPolicy policyWith(LendingPolicySetting s) {
        return switch (s.getKey()) {
            case StandardLendingPolicy.NAME -> configured.standard().with(s.getDurationInDays(),
                    s.getMaxActiveLendings(), s.getFineValuePerDayInCents());
            case AdaptiveLendingPolicy.NAME -> configured.adaptive().with(s.getDurationInDays(),
                    s.getMaxActiveLendings(), s.getFineValuePerDayInCents());
            default -> dynamic(s);
        };
    }

    /** A change that no longer fits a new setup-time configuration must not stop the lendings: it is ignored. */
    private static <P extends LendingPolicy> P changed(P policy, LendingPolicySetting setting,
            BiFunction<P, LendingPolicySetting, P> change) {
        if (setting == null) {
            return policy;
        }
        try {
            return change.apply(policy, setting);
        } catch (IllegalArgumentException ex) {
            log.error("The change to the {} policy is not valid with the current configuration and was ignored: {}",
                    policy.getName(), ex.getMessage());
            return policy;
        }
    }

    private static DynamicLendingPolicy dynamic(LendingPolicySetting s) {
        return new DynamicLendingPolicy(s.getName(), s.getDescription(), s.getDurationInDays(),
                s.getMaxActiveLendings(), s.getFineValuePerDayInCents(), s.getPriority(),
                new DynamicLendingPolicy.Criteria(s.getCriteriaMinActive(), s.getCriteriaMaxActive(),
                        s.getCriteriaReaderKeyword(), s.getCriteriaBookGenre()));
    }
}
