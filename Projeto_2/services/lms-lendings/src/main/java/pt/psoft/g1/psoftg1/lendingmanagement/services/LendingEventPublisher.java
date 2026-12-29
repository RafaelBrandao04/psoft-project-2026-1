package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.lendingmanagement.model.BookCopyLoss;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lending events written to the outbox in the caller's transaction (Transactional Outbox). The payloads are the union of
 * what the consumers read (lms-books: copyId; lms-readers: reader, title, dates, fine), as their Pact contracts state.
 * Dates are ISO strings, so the payload does not depend on the ObjectMapper configuration.
 */
@Component
@RequiredArgsConstructor
public class LendingEventPublisher {

    static final String AGGREGATE = "Lending";
    static final String LOSS_AGGREGATE = "BookCopyLossSaga";
    static final String HISTORY_AGGREGATE = "LendingHistory";

    private final OutboxWriter outboxWriter;
    private final RabbitmqProperties rabbitmqProperties;

    public void lendingCreated(Lending lending) {
        Map<String, Object> payload = base(lending);
        payload.put("bookTitle", lending.getBookTitle());
        payload.put("isbn", lending.getIsbn());
        payload.put("genre", lending.getGenre());
        payload.put("copyId", lending.getCopyId());
        payload.put("startDate", lending.getStartDate().toString());
        payload.put("limitDate", lending.getLimitDate().toString());
        payload.put("policyName", lending.getPolicyName());
        enqueue(lending, "LendingCreated", keys().getLendingCreated(), payload);
    }

    public void lendingRenewed(Lending lending) {
        Map<String, Object> payload = base(lending);
        payload.put("isbn", lending.getIsbn());
        payload.put("copyId", lending.getCopyId());
        payload.put("limitDate", lending.getLimitDate().toString());
        payload.put("renewalCount", lending.getRenewalCount());
        enqueue(lending, "LendingRenewed", keys().getLendingRenewed(), payload);
    }

    public void lendingReturned(Lending lending) {
        Map<String, Object> payload = base(lending);
        payload.put("bookTitle", lending.getBookTitle());
        payload.put("isbn", lending.getIsbn());
        payload.put("copyId", lending.getCopyId());
        payload.put("returnedDate", lending.getReturnedDate().toString());
        payload.put("daysDelayed", lending.getDaysDelayed(lending.getReturnedDate()));
        payload.put("fineValueInCents", lending.getFineValueInCents(lending.getReturnedDate()).orElse(0));
        enqueue(lending, "LendingReturned", keys().getLendingReturned(), payload);
    }

    public void lendingOverdue(Lending lending, LocalDate today) {
        Map<String, Object> payload = base(lending);
        payload.put("bookTitle", lending.getBookTitle());
        payload.put("isbn", lending.getIsbn());
        payload.put("limitDate", lending.getLimitDate().toString());
        payload.put("daysOverdue", lending.getDaysDelayed(today));
        payload.put("fineValueInCents", lending.getFineValueInCents(today).orElse(0));
        enqueue(lending, "LendingOverdue", keys().getLendingOverdue(), payload);
    }

    /**
     * One page of every lending, for who has to rebuild the statistics. Not LendingCreated again: lms-readers would
     * notify the readers of lendings they already know. A lost copy has no returnedDate.
     */
    public void lendingHistory(int page, boolean last, List<Lending> lendings) {
        List<Map<String, Object>> facts = new ArrayList<>();
        for (Lending lending : lendings) {
            Map<String, Object> fact = new LinkedHashMap<>();
            fact.put("lendingNumber", lending.getLendingNumber());
            fact.put("isbn", lending.getIsbn());
            fact.put("startDate", lending.getStartDate().toString());
            fact.put("returnedDate", lending.getReturnedDate() == null ? null : lending.getReturnedDate().toString());
            facts.add(fact);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("page", page);
        payload.put("last", last);
        payload.put("lendings", facts);
        outboxWriter.enqueue(HISTORY_AGGREGATE, "page-" + page, "LendingHistorySnapshot",
                keys().getLendingHistorySnapshot(), null, payload);
    }

    /** RF3 request: lms-books and lms-readers receive it in parallel. */
    public void bookCopyLossReported(BookCopyLoss loss) {
        enqueue(loss, "BookCopyLossReported", keys().getBookCopyLossReported(), lossPayload(loss));
    }

    /** RF3 compensation: each participant undoes its step only if this Saga made it. */
    public void bookCopyLossCancelled(BookCopyLoss loss, String reason) {
        Map<String, Object> payload = lossPayload(loss);
        payload.put("reason", reason);
        enqueue(loss, "BookCopyLossCancelled", keys().getBookCopyLossCancelled(), payload);
    }

    private static Map<String, Object> lossPayload(BookCopyLoss loss) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sagaId", loss.getSagaId().toString());
        payload.put("lendingNumber", loss.getLendingNumber());
        payload.put("isbn", loss.getIsbn());
        payload.put("copyId", loss.getCopyId());
        payload.put("readerNumber", loss.getReaderNumber());
        return payload;
    }

    private void enqueue(BookCopyLoss loss, String eventType, String routingKey, Map<String, Object> payload) {
        outboxWriter.enqueue(LOSS_AGGREGATE, loss.getSagaId().toString(), eventType, routingKey, loss.getSagaId(),
                payload);
    }

    private static Map<String, Object> base(Lending lending) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("lendingNumber", lending.getLendingNumber());
        payload.put("readerNumber", lending.getReaderNumber());
        return payload;
    }

    private void enqueue(Lending lending, String eventType, String routingKey, Map<String, Object> payload) {
        outboxWriter.enqueue(AGGREGATE, lending.getLendingNumber(), eventType, routingKey, null, payload);
    }

    private RabbitmqProperties.RoutingKeys keys() {
        return rabbitmqProperties.getRoutingKeys();
    }
}
