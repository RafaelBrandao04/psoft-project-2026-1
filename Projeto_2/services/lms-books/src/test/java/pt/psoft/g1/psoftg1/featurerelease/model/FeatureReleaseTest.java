package pt.psoft.g1.psoftg1.featurerelease.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import pt.psoft.g1.psoftg1.shared.release.Cohort;
import pt.psoft.g1.psoftg1.shared.release.ReleaseStage;

/** The rules of a release (ISSUE-22 / #51): valid audiences only, normalised, and nothing changes on a refusal. */
class FeatureReleaseTest {

    private static final Instant T0 = Instant.parse("2026-12-28T10:00:00Z");

    @Test
    void aFeatureThatWasNeverReleasedIsShownToNobody() {
        FeatureRelease release = FeatureRelease.off("related-books", T0);
        assertThat(release.getStage()).isEqualTo(ReleaseStage.OFF);
        assertThat(release.getChangedAt()).isEqualTo(T0);
        assertThat(release.decide("maria@gmail.com").exposed()).isFalse();
        assertThatThrownBy(() -> FeatureRelease.off(" ", T0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FeatureRelease.off(null, T0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aChangeNormalisesAndSortsTheAudiencesAndRecordsWhoWhenAndWhy() {
        FeatureRelease release = FeatureRelease.off("related-books", T0);
        Instant t1 = T0.plusSeconds(60);
        release.change(ReleaseStage.BETA, List.of(" Maria@Gmail.com"), List.of("pedro@gmail.com", "JOAO@gmail.com",
                "joao@gmail.com"), "maria@gmail.com", "beta for 2 readers", t1);

        assertThat(release.getStage()).isEqualTo(ReleaseStage.BETA);
        assertThat(release.getInternalUsers()).containsExactly("maria@gmail.com");
        assertThat(release.getBetaUsers()).containsExactly("joao@gmail.com", "pedro@gmail.com");
        assertThat(release.getChangedBy()).isEqualTo("maria@gmail.com");
        assertThat(release.getChangedAt()).isEqualTo(t1);
        assertThat(release.getReason()).isEqualTo("beta for 2 readers");
        assertThat(release.decide("JOAO@gmail.com").cohort()).isEqualTo(Cohort.BETA);
        assertThat(release.decide("joao@gmail.com").exposed()).isTrue();
        assertThat(release.decide("manuel@gmail.com").exposed()).isFalse();
        assertThatThrownBy(() -> release.getBetaUsers().add("x@y")).isInstanceOf(UnsupportedOperationException.class);

        release.change(ReleaseStage.GENERAL, null, null, "maria@gmail.com", null, t1);
        assertThat(release.getInternalUsers()).isEmpty();
        assertThat(release.getBetaUsers()).isEmpty();
        assertThat(release.decide("manuel@gmail.com").exposed()).isTrue();
    }

    @Test
    void anInvalidChangeIsRefusedAndLeavesTheReleaseAsItWas() {
        FeatureRelease release = FeatureRelease.off("related-books", T0);
        release.change(ReleaseStage.INTERNAL, List.of("maria@gmail.com"), List.of(), "maria@gmail.com", "start", T0);

        assertRefused(release, ReleaseStage.BETA, List.of("maria@gmail.com"), List.of("not-an-email"), "ok");
        assertRefused(release, ReleaseStage.BETA, List.of("a,b@gmail.com"), List.of(), "ok");
        assertRefused(release, ReleaseStage.BETA, List.of(" "), List.of(), "ok");
        assertRefused(release, ReleaseStage.BETA, List.of(), List.of("joao @gmail.com"), "ok");
        assertRefused(release, ReleaseStage.BETA, List.of(), List.of(), "x".repeat(FeatureRelease.MAX_REASON + 1));
        List<String> tooMany = new ArrayList<>();
        for (int i = 0; i <= FeatureRelease.MAX_AUDIENCE; i++) {
            tooMany.add("reader" + i + "@lms.pt");
        }
        assertRefused(release, ReleaseStage.BETA, List.of(), tooMany, "ok");
        assertThatThrownBy(() -> release.change(null, List.of(), List.of(), "maria@gmail.com", "ok", T0))
                .isInstanceOf(NullPointerException.class);

        assertThat(release.getStage()).isEqualTo(ReleaseStage.INTERNAL);
        assertThat(release.getInternalUsers()).containsExactly("maria@gmail.com");
        assertThat(release.getReason()).isEqualTo("start");

        // exactly at the limits it is accepted
        release.change(ReleaseStage.BETA, List.of(), tooMany.subList(0, FeatureRelease.MAX_AUDIENCE),
                "maria@gmail.com", "x".repeat(FeatureRelease.MAX_REASON), T0);
        assertThat(release.getBetaUsers()).hasSize(FeatureRelease.MAX_AUDIENCE);
    }

    private static void assertRefused(FeatureRelease release, ReleaseStage stage, List<String> internal,
            List<String> beta, String reason) {
        assertThatThrownBy(() -> release.change(stage, internal, beta, "maria@gmail.com", reason, T0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
