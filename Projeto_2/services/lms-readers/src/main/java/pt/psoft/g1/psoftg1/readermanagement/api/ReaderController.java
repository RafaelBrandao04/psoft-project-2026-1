package pt.psoft.g1.psoftg1.readermanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.external.service.ApiNinjasService;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.services.CreateReaderRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;
import pt.psoft.g1.psoftg1.readermanagement.services.SearchReadersQuery;
import pt.psoft.g1.psoftg1.readermanagement.services.UpdateReaderRequest;
import pt.psoft.g1.psoftg1.shared.api.ListResponse;
import pt.psoft.g1.psoftg1.shared.model.Role;
import pt.psoft.g1.psoftg1.shared.services.ConcurrencyService;
import pt.psoft.g1.psoftg1.shared.services.FileStorageService;
import pt.psoft.g1.psoftg1.shared.services.SearchRequest;

import java.util.List;
import java.util.Optional;

/**
 * Decoupled ReaderController preserving P1 REST endpoints (ASR-COMPAT)
 * using stateless JWT extraction without calling lms-authnusers or lms-lendings.
 */
@Tag(name = "Readers", description = "Endpoints to manage readers")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/readers")
public class ReaderController {

    private final ReaderService readerService;
    private final ReaderViewMapper readerViewMapper;
    private final ConcurrencyService concurrencyService;
    private final FileStorageService fileStorageService;
    private final ApiNinjasService apiNinjasService;

    @Operation(summary = "Gets the reader data if authenticated as Reader or all readers if authenticated as Librarian")
    @GetMapping
    public ResponseEntity<?> getData(Authentication authentication) {
        if (!hasRole(authentication, Role.LIBRARIAN) && !hasRole(authentication, Role.ADMIN)) {
            String username = extractUsername(authentication);
            ReaderDetails readerDetails = readerService.findByUsername(username)
                    .orElseThrow(() -> new NotFoundException(ReaderDetails.class, username));
            return ResponseEntity.ok()
                    .eTag(Long.toString(readerDetails.getVersion()))
                    .body(readerViewMapper.toReaderView(readerDetails));
        }
        return ResponseEntity.ok().body(readerViewMapper.toReaderView(readerService.findAll()));
    }

    @Operation(summary = "Gets reader by number")
    @GetMapping(value = "/{year}/{seq}")
    public ResponseEntity<ReaderQuoteView> findByReaderNumber(
            @PathVariable("year") @Parameter(description = "The year of the Reader to find") final Integer year,
            @PathVariable("seq") @Parameter(description = "The sequential of the Reader to find") final Integer seq) {
        String readerNumber = year + "/" + seq;
        ReaderDetails readerDetails = readerService.findByReaderNumber(readerNumber)
                .orElseThrow(() -> new NotFoundException("Could not find reader from specified reader number"));

        ReaderQuoteView view = readerViewMapper.toReaderQuoteView(readerDetails);
        int birthYear = readerDetails.getBirthDate().getBirthDate().getYear();
        int birthMonth = readerDetails.getBirthDate().getBirthDate().getMonthValue();
        view.setQuote(apiNinjasService.getRandomEventFromYearMonth(birthYear, birthMonth));

        return ResponseEntity.ok()
                .eTag(Long.toString(readerDetails.getVersion()))
                .body(view);
    }

    @Operation(summary = "Gets a list of Readers by phoneNumber")
    @GetMapping(params = "phoneNumber")
    public ListResponse<ReaderView> findByPhoneNumber(
            @RequestParam(name = "phoneNumber", required = false) final String phoneNumber) {
        List<ReaderDetails> list = readerService.findByPhoneNumber(phoneNumber);
        if (list.isEmpty()) {
            throw new NotFoundException(ReaderDetails.class, phoneNumber);
        }
        return new ListResponse<>(readerViewMapper.toReaderView(list));
    }

    @RolesAllowed(Role.LIBRARIAN)
    @GetMapping(params = "name")
    public ListResponse<ReaderView> findByReaderName(@RequestParam("name") final String name) {
        List<ReaderDetails> list = readerService.findByFullNameContaining(name);
        if (list.isEmpty()) {
            throw new NotFoundException("Could not find reader with name: " + name);
        }
        return new ListResponse<>(readerViewMapper.toReaderView(list));
    }

    @Operation(summary = "Gets a specific reader photo")
    @GetMapping("/{year}/{seq}/photo")
    public ResponseEntity<byte[]> getSpecificReaderPhoto(
            @PathVariable("year") final Integer year,
            @PathVariable("seq") final Integer seq,
            Authentication authentication) {
        String requestedNumber = year + "/" + seq;
        if (!hasRole(authentication, Role.LIBRARIAN) && !hasRole(authentication, Role.ADMIN)) {
            String username = extractUsername(authentication);
            ReaderDetails loggedReader = readerService.findByUsername(username)
                    .orElseThrow(() -> new NotFoundException(ReaderDetails.class, username));
            if (!requestedNumber.equals(loggedReader.getReaderNumber())) {
                throw new AccessDeniedException("Reader does not have permission to view another reader's photo");
            }
        }
        ReaderDetails readerDetails = readerService.findByReaderNumber(requestedNumber)
                .orElseThrow(() -> new NotFoundException(ReaderDetails.class, requestedNumber));
        return buildPhotoResponse(readerDetails);
    }

    @Operation(summary = "Gets the authenticated reader photo")
    @GetMapping("/photo")
    public ResponseEntity<byte[]> getReaderOwnPhoto(Authentication authentication) {
        String username = extractUsername(authentication);
        ReaderDetails readerDetails = readerService.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Could not find a valid reader from current auth"));
        return buildPhotoResponse(readerDetails);
    }

    @Operation(summary = "Creates a reader")
    @PostMapping(consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ReaderView> createReader(@Valid CreateReaderRequest readerRequest) {
        MultipartFile file = readerRequest.getPhoto();
        String fileName = fileStorageService.getRequestPhoto(file);
        ReaderDetails readerDetails = readerService.create(readerRequest, fileName);

        final var newReaderUri = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/")
                .path(readerDetails.getReaderNumber())
                .build().toUri();

        return ResponseEntity.created(newReaderUri)
                .eTag(Long.toString(readerDetails.getVersion()))
                .body(readerViewMapper.toReaderView(readerDetails));
    }

    @Operation(summary = "Deletes the authenticated reader photo")
    @DeleteMapping("/photo")
    public ResponseEntity<Void> deleteReaderPhoto(Authentication authentication) {
        String username = extractUsername(authentication);
        ReaderDetails readerDetails = readerService.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Could not find a valid reader from current auth"));
        if (readerDetails.getPhotoURI() == null) {
            throw new NotFoundException("Reader has no photo to delete");
        }
        String photoFile = readerDetails.getPhotoURI();
        Optional<ReaderDetails> updated = readerService.removeReaderPhoto(
                readerDetails.getReaderNumber(), readerDetails.getVersion());
        fileStorageService.deleteFile(photoFile);
        return ResponseEntity.ok()
                .eTag(Long.toString(updated.orElse(readerDetails).getVersion()))
                .build();
    }

    @Operation(summary = "Updates the authenticated reader")
    @RolesAllowed(Role.READER)
    @PatchMapping
    public ResponseEntity<ReaderView> updateReader(
            @Valid UpdateReaderRequest readerRequest,
            Authentication authentication,
            final WebRequest request) {
        final String ifMatchValue = request.getHeader(ConcurrencyService.IF_MATCH);
        if (ifMatchValue == null || ifMatchValue.isEmpty() || "null".equals(ifMatchValue)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You must issue a conditional PATCH using 'if-match'");
        }
        String username = extractUsername(authentication);
        String fileName = fileStorageService.getRequestPhoto(readerRequest.getPhoto());
        ReaderDetails updated = readerService.updateByUsername(
                username, readerRequest, concurrencyService.getVersionFromIfMatchHeader(ifMatchValue), fileName);

        return ResponseEntity.ok()
                .eTag(Long.toString(updated.getVersion()))
                .body(readerViewMapper.toReaderView(updated));
    }

    @PostMapping("/search")
    public ListResponse<ReaderView> searchReaders(
            @RequestBody final SearchRequest<SearchReadersQuery> request) {
        List<ReaderDetails> readerList = readerService.searchReaders(request.getPage(), request.getQuery());
        return new ListResponse<>(readerViewMapper.toReaderView(readerList));
    }

    private ResponseEntity<byte[]> buildPhotoResponse(ReaderDetails readerDetails) {
        if (readerDetails.getPhotoURI() == null || readerDetails.getPhotoURI().isBlank()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        byte[] image = fileStorageService.getFile(readerDetails.getPhotoURI());
        if (image == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        String ext = fileStorageService.getExtension(readerDetails.getPhotoURI())
                .orElseThrow(() -> new ValidationException("Unable to get file extension"));
        MediaType mediaType = "png".equalsIgnoreCase(ext) ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(mediaType).body(image);
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        String expected = "ROLE_" + role;
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (expected.equals(authority.getAuthority()) || role.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Extracts username from the stateless JWT sub claim ("{userId},{username}") issued by lms-authnusers.
     */
    private String extractUsername(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("User is not logged in");
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String sub = jwt.getSubject();
            if (sub != null && sub.contains(",")) {
                return sub.split(",", 2)[1];
            }
            if (sub != null && !sub.isBlank()) {
                return sub;
            }
        }
        String name = authentication.getName();
        if (name != null && name.contains(",")) {
            return name.split(",", 2)[1];
        }
        if (name == null || name.isBlank()) {
            throw new AccessDeniedException("User is not logged in");
        }
        return name;
    }
}
