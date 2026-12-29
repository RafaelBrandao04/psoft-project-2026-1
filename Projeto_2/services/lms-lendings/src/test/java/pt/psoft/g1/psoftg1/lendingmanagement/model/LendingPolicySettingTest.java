package pt.psoft.g1.psoftg1.lendingmanagement.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LendingPolicySettingTest {

    @Test
    void theKeyIgnoresCaseAndSpaces() {
        LendingPolicySetting setting = new LendingPolicySetting(" Vip ", "Long loans", 50);

        assertThat(setting.getKey()).isEqualTo("VIP").isEqualTo(LendingPolicySetting.keyOf("vip"));
        assertThat(setting.getName()).isEqualTo("Vip");
        assertThat(setting.getDescription()).isEqualTo("Long loans");
        assertThat(setting.getPriority()).isEqualTo(50);
        assertThat(LendingPolicySetting.keyOf(null)).isEmpty();
    }

    @Test
    void keepsTheParametersAndTheCriteria() {
        LendingPolicySetting setting = new LendingPolicySetting("VIP", null, 50);
        setting.changeParameters(45, 9, 100);
        setting.applyOnlyTo(1, 3, "vip", "Infantil");

        assertThat(setting.getDurationInDays()).isEqualTo(45);
        assertThat(setting.getMaxActiveLendings()).isEqualTo(9);
        assertThat(setting.getFineValuePerDayInCents()).isEqualTo(100);
        assertThat(setting.getCriteriaMinActive()).isEqualTo(1);
        assertThat(setting.getCriteriaMaxActive()).isEqualTo(3);
        assertThat(setting.getCriteriaReaderKeyword()).isEqualTo("vip");
        assertThat(setting.getCriteriaBookGenre()).isEqualTo("Infantil");
    }

    /** The name is kept in each lending (32 characters). */
    @Test
    void theNameIsRequiredAndLimited() {
        assertThat(new LendingPolicySetting("X".repeat(32), null, 0).getName()).hasSize(32);
        assertThatThrownBy(() -> new LendingPolicySetting("X".repeat(33), null, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LendingPolicySetting(" ", null, 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Policy name is required");
        assertThatThrownBy(() -> new LendingPolicySetting(null, null, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
