package pt.psoft.g1.psoftg1.lendingmanagement.services;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/** Body of P1. The maximum and the fine are optional: without them the policy keeps the ones it has. */
@Data
public class UpdateLendingPolicyRequest {

    @Positive(message = "Lending duration must be greater than zero")
    private int durationInDays;

    @Positive(message = "Maximum simultaneous lendings must be greater than zero")
    private Integer maxSimultaneousLendings;

    @PositiveOrZero(message = "The fine cannot be negative")
    private Integer fineValuePerDayInCents;
}
