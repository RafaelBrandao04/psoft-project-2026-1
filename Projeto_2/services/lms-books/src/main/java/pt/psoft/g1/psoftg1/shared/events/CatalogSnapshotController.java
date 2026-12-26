package pt.psoft.g1.psoftg1.shared.events;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Operational endpoint of the command side: rebuild the read model from the current catalogue. */
@Tag(name = "Catalogue read model", description = "Republication of the catalogue to the query side")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/catalog")
public class CatalogSnapshotController {

    private final CatalogSnapshotService snapshotService;

    @Operation(summary = "Republishes every author, book and copy, so the query side can rebuild its read model")
    @PostMapping("/republish")
    public ResponseEntity<CatalogSnapshotService.Snapshot> republish() {
        return ResponseEntity.accepted().body(snapshotService.republishAll());
    }
}
