package pt.psoft.g1.psoftg1.lendingmanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.lendingmanagement.services.CreateLendingPolicyRequest;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingPolicyService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.UpdateLendingPolicyRequest;

import java.util.List;

/** Administration of the lending policies while the system runs, with the API of P1. */
@Tag(name = "Lending policies", description = "Lending policies in force and their changes at runtime")
@RestController
@RequestMapping("/api/admin/lending-policies")
@RequiredArgsConstructor
public class LendingPolicyController {

    private final LendingPolicyService policyService;

    @Operation(summary = "Lists the policies in force, highest priority first")
    @GetMapping
    public List<LendingPolicyView> list() {
        return policyService.current().policies().stream().map(LendingPolicyView::from).toList();
    }

    @Operation(summary = "Gets a policy by name")
    @GetMapping("/{policyName}")
    public LendingPolicyView get(@PathVariable final String policyName) {
        return LendingPolicyView.from(policyService.get(policyName));
    }

    @Operation(summary = "Changes the period, the maximum of lendings or the fine of a policy")
    @PutMapping("/{policyName}")
    public LendingPolicyView update(@PathVariable final String policyName,
            @Valid @RequestBody final UpdateLendingPolicyRequest request) {
        return LendingPolicyView.from(policyService.update(policyName, request.getDurationInDays(),
                request.getMaxSimultaneousLendings(), request.getFineValuePerDayInCents()));
    }

    @Operation(summary = "Creates a dynamic policy, or replaces the one with the same name")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LendingPolicyView create(@Valid @RequestBody final CreateLendingPolicyRequest request) {
        return LendingPolicyView.from(policyService.define(request.toSetting()));
    }

    @Operation(summary = "Removes a dynamic policy, or returns STANDARD or ADAPTIVE to the setup-time values")
    @DeleteMapping("/{policyName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable final String policyName) {
        policyService.remove(policyName);
    }
}
