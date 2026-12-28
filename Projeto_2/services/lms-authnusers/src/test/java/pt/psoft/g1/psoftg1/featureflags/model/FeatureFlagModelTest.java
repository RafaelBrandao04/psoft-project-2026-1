package pt.psoft.g1.psoftg1.featureflags.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests targeting {@code pt.psoft.g1.psoftg1.featureflags.model.*} for PITest mutation coverage
 * and cross-language SHA-256 bucketing parity with {@code campaigns/rollout-release/gradual/gradual_release_cohort.py}.
 */
class FeatureFlagModelTest {

    private static final String FLAG_KEY = "enhanced-account-profile";

    @ParameterizedTest
    @CsvSource({
            "enhanced-account-profile, 1, 65",
            "enhanced-account-profile, 42, 54",
            "enhanced-account-profile, 100, 67",
            "enhanced-account-profile, user-001, 27",
            "enhanced-account-profile, user-050, 4",
            "enhanced-account-profile, user-099, 42"
    })
    void rolloutBucketMatchesCrossLanguageSha256Vectors(
            final String flagKey,
            final String subjectKey,
            final int expectedBucket) {
        assertEquals(expectedBucket, RolloutBucket.compute(flagKey, subjectKey));
        assertEquals(expectedBucket, RolloutBucket.compute(flagKey, subjectKey));
    }

    @Test
    void rolloutBucketAlwaysFallsInZeroToNinetyNineAndDistributesWell() {
        final Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            final int bucket = RolloutBucket.compute(FLAG_KEY, "subject-" + i);
            assertTrue(bucket >= 0 && bucket < 100, "bucket out of bounds: " + bucket);
            seen.add(bucket);
        }
        assertTrue(seen.size() >= 90, "expected good bucket spread, got " + seen.size());
    }

    @Test
    void rolloutBucketRejectsNullOrBlankInputs() {
        assertThrows(IllegalArgumentException.class, () -> RolloutBucket.compute(null, "1"));
        assertThrows(IllegalArgumentException.class, () -> RolloutBucket.compute("   ", "1"));
        assertThrows(IllegalArgumentException.class, () -> RolloutBucket.compute(FLAG_KEY, null));
        assertThrows(IllegalArgumentException.class, () -> RolloutBucket.compute(FLAG_KEY, ""));
    }

    @Test
    void createValidatesAndInitializesAllFields() {
        final Instant before = Instant.now();
        final FeatureFlag flag = FeatureFlag.create(
                FLAG_KEY, true, 0, "Enhanced profile", "  maria@gmail.com  ", "initial-dark");
        final Instant after = Instant.now();

        assertEquals(FLAG_KEY, flag.getFlagKey());
        assertTrue(flag.isEnabled());
        assertEquals(0, flag.getRolloutPercentage());
        assertEquals("Enhanced profile", flag.getDescription());
        assertEquals("maria@gmail.com", flag.getUpdatedBy());
        assertEquals("initial-dark", flag.getLastChangeReason());
        assertNotNull(flag.getUpdatedAt());
        assertFalse(flag.getUpdatedAt().isBefore(before));
        assertFalse(flag.getUpdatedAt().isAfter(after));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " ", "a", "UpperCase", "-leading", "bad/key", "with space" })
    void createRejectsInvalidFlagKeys(final String badKey) {
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(badKey, true, 10, "desc", "actor", "reason"));
    }

    @Test
    void createRejectsNullFlagKeyTooLongKeyAndInvalidActors() {
        final String tooLong = "a".repeat(101);
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(null, true, 10, "desc", "actor", "reason"));
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(tooLong, true, 10, "desc", "actor", "reason"));
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(FLAG_KEY, true, 10, "desc", null, "reason"));
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(FLAG_KEY, true, 10, "desc", "   ", "reason"));
    }

    @ParameterizedTest
    @ValueSource(ints = { -1, -50, 101, 200 })
    void createAndUpdateRejectOutOfRangePercentages(final int badPct) {
        assertThrows(IllegalArgumentException.class,
                () -> FeatureFlag.create(FLAG_KEY, true, badPct, "desc", "actor", "reason"));

        final FeatureFlag flag = FeatureFlag.create(FLAG_KEY, true, 10, "desc", "actor", "init");
        assertThrows(IllegalArgumentException.class,
                () -> flag.updateRollout(true, badPct, "actor", "bad"));
    }

    @Test
    void updateRolloutValidatesActorAndUpdatesState() {
        final FeatureFlag flag = FeatureFlag.create(FLAG_KEY, true, 0, "desc", "init-actor", "init");
        assertThrows(IllegalArgumentException.class, () -> flag.updateRollout(true, 10, null, "bad"));
        assertThrows(IllegalArgumentException.class, () -> flag.updateRollout(true, 10, "", "bad"));

        final Instant previousUpdatedAt = flag.getUpdatedAt();
        flag.updateRollout(false, 100, "  ops-user  ", "kill-switch-test");

        assertFalse(flag.isEnabled());
        assertEquals(100, flag.getRolloutPercentage());
        assertEquals("ops-user", flag.getUpdatedBy());
        assertEquals("kill-switch-test", flag.getLastChangeReason());
        assertFalse(flag.getUpdatedAt().isBefore(previousUpdatedAt));
    }

    @Test
    void evaluateForHandlesExactBoundariesAndKillSwitch() {
        // user-050 deterministically hashes to bucket 4
        final String subject = "user-050";
        assertEquals(4, RolloutBucket.compute(FLAG_KEY, subject));

        final FeatureFlag flag = FeatureFlag.create(FLAG_KEY, true, 0, "desc", "actor", "stage-0");
        final FeatureFlagEvaluation at0 = flag.evaluateFor(subject);
        assertEquals(FLAG_KEY, at0.flagKey());
        assertFalse(at0.active());
        assertEquals(4, at0.bucket());
        assertEquals(0, at0.rolloutPercentage());
        assertTrue(at0.flagEnabled());

        // bucket == rolloutPercentage must be excluded (strictly less-than)
        flag.updateRollout(true, 4, "actor", "boundary-excluded");
        assertFalse(flag.evaluateFor(subject).active());

        // bucket == rolloutPercentage - 1 must be included
        flag.updateRollout(true, 5, "actor", "boundary-included");
        assertTrue(flag.evaluateFor(subject).active());

        // 100% with kill switch disabled must remain inactive
        flag.updateRollout(false, 100, "actor", "kill-switch");
        final FeatureFlagEvaluation killed = flag.evaluateFor(subject);
        assertFalse(killed.active());
        assertFalse(killed.flagEnabled());
        assertEquals(100, killed.rolloutPercentage());
    }

    @Test
    void progressiveRingsAreStrictlyMonotonicAndReversible() {
        final int[] rings = { 0, 10, 25, 50, 100 };
        final FeatureFlag flag = FeatureFlag.create(FLAG_KEY, true, 0, "desc", "actor", "start");

        Set<String> previousActive = Set.of();
        for (final int pct : rings) {
            flag.updateRollout(true, pct, "actor", "stage-" + pct);
            final Set<String> currentActive = new HashSet<>();
            for (int i = 0; i < 200; i++) {
                final String subject = "cohort-" + i;
                if (flag.evaluateFor(subject).active()) {
                    currentActive.add(subject);
                }
            }
            assertTrue(currentActive.containsAll(previousActive),
                    "monotonicity violated at stage " + pct + "%");
            if (pct == 0) {
                assertEquals(0, currentActive.size());
            } else if (pct == 100) {
                assertEquals(200, currentActive.size());
            }
            previousActive = currentActive;
        }

        // Reversibility: stepping back from 100% -> 50% -> 10% -> 0%
        flag.updateRollout(true, 50, "actor", "rollback-50");
        final Set<String> at50 = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            final String subject = "cohort-" + i;
            if (flag.evaluateFor(subject).active()) {
                at50.add(subject);
            }
        }
        flag.updateRollout(true, 10, "actor", "rollback-10");
        for (int i = 0; i < 200; i++) {
            final String subject = "cohort-" + i;
            if (flag.evaluateFor(subject).active()) {
                assertTrue(at50.contains(subject));
            }
        }
        flag.updateRollout(true, 0, "actor", "rollback-0");
        for (int i = 0; i < 200; i++) {
            assertFalse(flag.evaluateFor("cohort-" + i).active());
        }
    }
}
