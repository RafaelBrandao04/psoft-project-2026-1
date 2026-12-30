package pt.psoft.g1.psoftg1.lendingmanagement.eligibility;

import com.fasterxml.jackson.annotation.JsonInclude;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.LocalDate;

/** Whether a reader may take a book home today and, if so, until when. refusal is null exactly when eligible. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LendingEligibility(String readerNumber, boolean eligible, String refusal, String policy,
                                 LocalDate limitDate, Integer activeLendings) {

    static LendingEligibility accepted(String readerNumber, String policy, LocalDate limitDate, int activeLendings) {
        return new LendingEligibility(readerNumber, true, null, policy, limitDate, activeLendings);
    }

    static LendingEligibility refused(String readerNumber, String refusal) {
        return new LendingEligibility(readerNumber, false, refusal, null, null, null);
    }

    /** The prediction and the lending that was really created say the same. */
    boolean agreesWith(Lending created) {
        return eligible && created.getPolicyName().equals(policy) && created.getLimitDate().equals(limitDate);
    }
}
