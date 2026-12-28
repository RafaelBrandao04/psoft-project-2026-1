package pt.psoft.g1.psoftg1.lendingmanagement.api;

import pt.psoft.g1.psoftg1.lendingmanagement.model.BookCopyLoss;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** State of an RF3 Saga, returned by the Process API and by its status resource. */
public record BookCopyLossView(
        UUID sagaId,
        String status,
        String lendingNumber,
        String readerNumber,
        String isbn,
        String copyId,
        LocalDate reportedDate,
        boolean copyMarkedLost,
        boolean readerBlocked,
        Instant requestedAt,
        Instant deadline,
        Instant finishedAt,
        String failureReason) {

    public static BookCopyLossView of(BookCopyLoss loss) {
        return new BookCopyLossView(loss.getSagaId(), loss.getStatus().name(), loss.getLendingNumber(),
                loss.getReaderNumber(), loss.getIsbn(), loss.getCopyId(), loss.getReportedDate(),
                loss.isCopyMarkedLost(), loss.isReaderBlocked(), loss.getRequestedAt(), loss.getDeadline(),
                loss.getFinishedAt(), loss.getFailureReason());
    }
}
