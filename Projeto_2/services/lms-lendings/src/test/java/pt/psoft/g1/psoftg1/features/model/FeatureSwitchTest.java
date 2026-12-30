package pt.psoft.g1.psoftg1.features.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FeatureSwitchTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");

    @ParameterizedTest(name = "enabled={0} exposure={1} preview={2}: visible={3}")
    @CsvSource({
        "true,  DARK,   false, false",
        "true,  DARK,   true,  true",
        "true,  PUBLIC, false, true",
        "true,  PUBLIC, true,  true",
        "false, DARK,   true,  false",
        "false, PUBLIC, false, false",
        "false, PUBLIC, true,  false"})
    void whoSeesTheFeature(boolean enabled, Exposure exposure, boolean preview, boolean visible) {
        assertThat(new FeatureSwitch("f", enabled, exposure).isVisible(preview)).isEqualTo(visible);
    }

    @ParameterizedTest(name = "enabled={0} exposure={1}: shadow={2}")
    @CsvSource({"true, DARK, true", "true, PUBLIC, false", "false, DARK, false", "false, PUBLIC, false"})
    void theShadowRunsOnlyInADarkLaunch(boolean enabled, Exposure exposure, boolean shadow) {
        assertThat(new FeatureSwitch("f", enabled, exposure).runsInShadow()).isEqualTo(shadow);
    }

    @Test
    void theKillSwitchKeepsTheExposure() {
        FeatureSwitch state = new FeatureSwitch("f", true, Exposure.DARK);

        state.change(false, null, "maria", "wrong dates", NOW);
        assertThat(state.isEnabled()).isFalse();
        assertThat(state.getExposure()).isEqualTo(Exposure.DARK);
        assertThat(state.getRevision()).isEqualTo(1);
        assertThat(state.getChangedBy()).isEqualTo("maria");
        assertThat(state.getChangedAt()).isEqualTo(NOW);
        assertThat(state.getReason()).isEqualTo("wrong dates");

        state.change(true, null, "maria", "fixed", NOW);
        assertThat(state.isVisible(false)).isFalse();
        assertThat(state.isVisible(true)).isTrue();
        assertThat(state.getRevision()).isEqualTo(2);
    }

    @Test
    void changingTheExposureDoesNotTurnTheFeatureOn() {
        FeatureSwitch state = new FeatureSwitch("f", false, Exposure.DARK);
        state.change(null, Exposure.PUBLIC, "maria", "release", NOW);
        assertThat(state.getExposure()).isEqualTo(Exposure.PUBLIC);
        assertThat(state.isVisible(true)).isFalse();
    }

    @Test
    void aChangeSaysWhatWhoAndWhy() {
        FeatureSwitch state = new FeatureSwitch("f", true, Exposure.DARK);
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(null, null, "maria", "why", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(false, null, null, "why", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(false, null, " ", "why", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(false, null, "maria", null, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(false, null, "maria", " ", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> state.change(false, null, "maria", "x".repeat(256), NOW));
        assertThat(state.getRevision()).isZero();
        assertThat(state.isEnabled()).isTrue();

        state.change(false, null, "maria", "x".repeat(255), NOW);
        assertThat(state.getRevision()).isEqualTo(1);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = " ")
    void aFeatureHasAName(String name) {
        assertThatIllegalArgumentException().isThrownBy(() -> new FeatureSwitch(name, true, Exposure.DARK));
    }

    @Test
    void aFeatureHasAnExposure() {
        assertThatIllegalArgumentException().isThrownBy(() -> new FeatureSwitch("f", true, null));
    }

    @Test
    void theHistoryKeepsTheStateAfterEachChange() {
        FeatureSwitch state = new FeatureSwitch("f", true, Exposure.DARK);
        state.change(false, Exposure.PUBLIC, "maria", "why", NOW);

        FeatureChange change = new FeatureChange(state);
        assertThat(change.getId()).isEqualTo("f#1");
        assertThat(change.getFeature()).isEqualTo("f");
        assertThat(change.getRevision()).isEqualTo(1);
        assertThat(change.isEnabled()).isFalse();
        assertThat(change.getExposure()).isEqualTo(Exposure.PUBLIC);
        assertThat(change.getChangedBy()).isEqualTo("maria");
        assertThat(change.getChangedAt()).isEqualTo(NOW);
        assertThat(change.getReason()).isEqualTo("why");

        state.change(true, null, "maria", "again", NOW);
        assertThat(new FeatureChange(state).isEnabled()).isTrue();
    }
}
