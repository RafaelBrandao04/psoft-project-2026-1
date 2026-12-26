package pt.psoft.g1.psoftg1.inventorymanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.inventorymanagement.model.BookCopy;
import pt.psoft.g1.psoftg1.inventorymanagement.services.BookCopyService;

import java.net.URI;
import java.util.Map;

/** Command side of the inventory: registering copies. They are read from the query side. */
@Tag(name = "Book copies", description = "Inventory of physical copies of a book")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/books/{isbn}/copies")
public class BookCopyController {

    private final BookCopyService copyService;

    @Operation(summary = "Registers a new copy of a book (AVAILABLE)")
    @PostMapping
    public ResponseEntity<BookCopyView> addCopy(@PathVariable("isbn") String isbn) {
        BookCopy copy = copyService.addCopy(isbn);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().pathSegment(copy.getCopyId()).build()
                .toUri();
        return ResponseEntity.created(location).eTag(Long.toString(copy.getVersion()))
                .body(new BookCopyView(copy.getCopyId(), copy.getIsbn(), copy.getStatus().name(),
                        copy.getLendingNumber(), Map.of("self", location.toString())));
    }
}
