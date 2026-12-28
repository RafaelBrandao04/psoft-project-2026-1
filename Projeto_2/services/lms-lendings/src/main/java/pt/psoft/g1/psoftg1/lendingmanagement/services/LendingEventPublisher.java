package pt.psoft.g1.psoftg1.lendingmanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;

import java.time.LocalDate;
import java.util.LinkedHashMap;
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
