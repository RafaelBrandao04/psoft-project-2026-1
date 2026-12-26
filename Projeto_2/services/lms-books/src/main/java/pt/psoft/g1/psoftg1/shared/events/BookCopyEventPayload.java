package pt.psoft.g1.psoftg1.shared.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 * State of a book copy after a change (BookCopyAdded, BookCopyStatusChanged and the RF3 replies).
 * {@code markedLost} and {@code errorReason} are the fields lms-lendings reads in the RF3 replies (events catalogue,
 * Saga RF3); {@code sagaId} is only set when the change belongs to that Saga; {@code lendingNumber} is the lending
 * that holds (or last held) the copy.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookCopyEventPayload(
        UUID sagaId,
        String isbn,
        String copyId,
        String status,
        Long version,
        String reason,
        Boolean markedLost,
        String errorReason,
        String lendingNumber) {
}
