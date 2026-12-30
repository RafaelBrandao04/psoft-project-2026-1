package pt.psoft.g1.psoftg1.lendingmanagement.recommendations;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.psoft.g1.psoftg1.shared.api.AuthenticatedUser;

import java.util.List;

/** The answer does not say which variant it is: knowing it could change what the reader does. */
@Tag(name = "Lendings", description = "Endpoints for managing Lendings")
@RestController
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService service;

    public record RecommendedBook(String isbn, String title, String genre) {
    }

    public record Recommendations(List<RecommendedBook> items) {
    }

    @Operation(summary = "Books the reader can borrow now and never borrowed")
    @GetMapping("/api/lendings/recommendations")
    public ResponseEntity<Recommendations> recommend(final Authentication authentication) {
        String reader = AuthenticatedUser.isLibrarian(authentication) ? null
                : AuthenticatedUser.username(authentication);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Recommendations(
                service.recommend(reader).stream()
                        .map(b -> new RecommendedBook(b.isbn(), b.title(), b.genre())).toList()));
    }
}
