package pt.psoft.g1.psoftg1.readermanagement.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** Same JSON as in P1. */
@Schema(description = "Reader with lending count")
public record ReaderCountView(ReaderView readerView, Long lendingCount) {
}
