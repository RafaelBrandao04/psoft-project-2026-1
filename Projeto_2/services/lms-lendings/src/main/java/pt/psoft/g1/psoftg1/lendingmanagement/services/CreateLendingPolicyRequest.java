package pt.psoft.g1.psoftg1.lendingmanagement.services;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingPolicySetting;

/** Body of P1. The last four fields are the criteria; the ones left out do not restrict the policy. */
@Data
public class CreateLendingPolicyRequest {

    @NotBlank(message = "Policy name is required")
    @Size(max = LendingPolicySetting.MAX_NAME_LENGTH)
    private String policyName;

    @Size(max = 512)
    private String description;

    @Positive(message = "Lending duration must be greater than zero")
    private int durationInDays;

    @Positive(message = "Maximum simultaneous lendings must be greater than zero")
    private int maxSimultaneousLendings;

    @PositiveOrZero(message = "The fine cannot be negative")
    private int fineValuePerDayInCents;

    private int priority;

    private Integer minActiveLendings;
    private Integer maxActiveLendings;

    @Size(max = 128)
    private String readerTypeKeyword;

    @Size(max = 128)
    private String bookGenre;

    public LendingPolicySetting toSetting() {
        LendingPolicySetting setting = new LendingPolicySetting(policyName, description, priority);
        setting.changeParameters(durationInDays, maxSimultaneousLendings, fineValuePerDayInCents);
        setting.applyOnlyTo(minActiveLendings, maxActiveLendings, readerTypeKeyword, bookGenre);
        return setting;
    }
}
