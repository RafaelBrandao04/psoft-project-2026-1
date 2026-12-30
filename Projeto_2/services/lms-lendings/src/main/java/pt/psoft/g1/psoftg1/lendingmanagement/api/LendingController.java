package pt.psoft.g1.psoftg1.lendingmanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.lendingmanagement.eligibility.LendingEligibilityShadow;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationService;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.services.CreateLendingRequest;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.SearchLendingQuery;
import pt.psoft.g1.psoftg1.lendingmanagement.services.SetLendingReturnedRequest;
import pt.psoft.g1.psoftg1.shared.api.AuthenticatedUser;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;
import pt.psoft.g1.psoftg1.shared.api.Page;
import pt.psoft.g1.psoftg1.shared.api.SearchRequest;
import pt.psoft.g1.psoftg1.shared.services.ConcurrencyService;

import java.util.List;

/**
 * The /api/lendings API of the P1 monolith, unchanged for its clients (ASR-COMPAT): same paths, roles, bodies,
 * representation, ETag / If-Match and status codes. One deliberate change: a reader may only renew his own lendings
 * (the monolith let any reader renew any lending).
 */
@Tag(name = "Lendings", description = "Endpoints for managing Lendings")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/lendings")
public class LendingController {

    private static final MediaType HAL_JSON = MediaType.parseMediaType("application/hal+json");

    private final LendingService lendingService;
    private final ConcurrencyService concurrencyService;
    private final LendingViewMapper viewMapper;
    private final LendingEligibilityShadow eligibilityShadow;
    private final RecommendationService recommendations;

    @Operation(summary = "Creates a new Lending")
    @PostMapping
    public ResponseEntity<LendingView> create(@Valid @RequestBody final CreateLendingRequest resource) {
        Lending lending;
        try {
            lending = lendingService.create(resource);
        } catch (LendingForbiddenException ex) {
            eligibilityShadow.afterRefused(resource.getReaderNumber(), resource.getIsbn());
            throw ex;
        }
        eligibilityShadow.afterCreated(lending);
        recommendations.afterLending(lending);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/" + lending.getLendingNumber()).build().toUri();
        return ResponseEntity.created(location)
                .contentType(HAL_JSON)
                .eTag(Long.toString(lending.getVersion()))
                .body(viewMapper.toLendingView(lending));
    }

    @Operation(summary = "Gets a specific Lending")
    @GetMapping("/{year}/{seq}")
    public ResponseEntity<LendingView> findByLendingNumber(final Authentication authentication,
            @PathVariable("year") final Integer year, @PathVariable("seq") final Integer seq) {
        Lending lending = find(year, seq);
        if (!AuthenticatedUser.isLibrarian(authentication)) {
            requireOwner(authentication, lending, "view");
        }
        return ResponseEntity.ok()
                .location(ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUri())
                .contentType(HAL_JSON)
                .eTag(Long.toString(lending.getVersion()))
                .body(viewMapper.toLendingView(lending));
    }

    @Operation(summary = "Sets a lending as returned")
    @PatchMapping("/{year}/{seq}")
    public ResponseEntity<LendingView> setLendingReturned(final Authentication authentication,
            @RequestHeader(value = ConcurrencyService.IF_MATCH, required = false)
            @Parameter(description = "Version for optimistic concurrency (e.g. \"0\"). If omitted, the current version "
                    + "is used.", example = "\"0\"") final String ifMatch,
            @PathVariable("year") final Integer year, @PathVariable("seq") final Integer seq,
            @Valid @RequestBody(required = false) final SetLendingReturnedRequest resource) {
        Lending existing = find(year, seq);
        requireOwner(authentication, existing, "edit");
        Lending lending = lendingService.setReturned(existing.getLendingNumber(), resource,
                desiredVersion(ifMatch, existing));
        return ResponseEntity.ok()
                .contentType(HAL_JSON)
                .eTag(Long.toString(lending.getVersion()))
                .body(viewMapper.toLendingView(lending));
    }

    @Operation(summary = "Renews an active lending")
    @PostMapping("/{year}/{seq}/renew")
    public ResponseEntity<LendingView> renewLending(final Authentication authentication,
            @RequestHeader(value = ConcurrencyService.IF_MATCH, required = false) final String ifMatch,
            @PathVariable("year") final Integer year, @PathVariable("seq") final Integer seq) {
        Lending existing = find(year, seq);
        if (!AuthenticatedUser.isLibrarian(authentication)) {
            requireOwner(authentication, existing, "renew");
        }
        Lending lending = lendingService.renew(existing.getLendingNumber(), desiredVersion(ifMatch, existing));
        return ResponseEntity.ok()
                .contentType(HAL_JSON)
                .eTag(Long.toString(lending.getVersion()))
                .body(viewMapper.toLendingView(lending));
    }

    @Operation(summary = "Get average lendings duration")
    @GetMapping("/avgDuration")
    public ResponseEntity<LendingsAverageDurationView> getAvgDuration() {
        return ResponseEntity.ok(new LendingsAverageDurationView(lendingService.getAverageDuration()));
    }

    @Operation(summary = "Get list of overdue lendings")
    @GetMapping("/overdue")
    public ListResponse<LendingView> getOverdueLendings(@Valid @RequestBody(required = false) final Page page) {
        List<Lending> overdue = lendingService.getOverdue(page);
        if (overdue.isEmpty()) {
            throw new NotFoundException("No lendings to show");
        }
        return new ListResponse<>(viewMapper.toLendingView(overdue));
    }

    @Operation(summary = "Search lendings")
    @PostMapping("/search")
    public ListResponse<LendingView> searchLendings(
            @Valid @RequestBody(required = false) final SearchRequest<SearchLendingQuery> request) {
        SearchRequest<SearchLendingQuery> r = request != null ? request : new SearchRequest<>();
        return new ListResponse<>(viewMapper.toLendingView(lendingService.search(r.getPage(), r.getQuery())));
    }

    private Lending find(Integer year, Integer seq) {
        String lendingNumber = year + "/" + seq;
        return lendingService.findByLendingNumber(lendingNumber)
                .orElseThrow(() -> new NotFoundException(Lending.class, lendingNumber));
    }

    private void requireOwner(Authentication authentication, Lending lending, String action) {
        String username = AuthenticatedUser.username(authentication);
        String readerNumber = lendingService.readerNumberOfUsername(username)
                .orElseThrow(() -> new NotFoundException("Reader not found for user " + username));
        if (!readerNumber.equals(lending.getReaderNumber())) {
            throw new AccessDeniedException("Reader does not have permission to " + action + " this lending");
        }
    }

    private long desiredVersion(String ifMatch, Lending existing) {
        if (ifMatch == null || ifMatch.isBlank() || "null".equals(ifMatch)) {
            return existing.getVersion();
        }
        return concurrencyService.getVersionFromIfMatchHeader(ifMatch);
    }
}
