package pt.psoft.g1.psoftg1.inventorymanagement.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/** A copy of a book, as returned by the command side (POST) and by the read model (GET). */
@Schema(description = "A copy of a book")
public record BookCopyView(String copyId, String isbn, String status, String lendingNumber,
        Map<String, Object> _links) {
}
