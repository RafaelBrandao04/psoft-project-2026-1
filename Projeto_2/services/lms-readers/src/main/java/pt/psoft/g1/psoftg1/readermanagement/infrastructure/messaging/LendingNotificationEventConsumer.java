package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationSender;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotencyService;

import java.util.Locale;
import java.util.Optional;

/**
 * RabbitMQ event consumer replacing the P1 in-process LendingNotificationListener (ISSUE-04 / ISSUE-08).
 * Consumes LendingCreated, LendingReturned, and LendingOverdue idempotently via processed_events
 * and resolves reader contact info locally from readers_1 (Database-per-Service).
 * [TODO(#39)] Validate live integration once lms-lendings (ISSUE-10) publishes these events.
 */
@Component
@RequiredArgsConstructor
public class LendingNotificationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(LendingNotificationEventConsumer.class);
    private static final String CONSUMER_NAME = "lms-readers.lending-notifications";

    private final NotificationSender notificationSender;
    private final ReaderRepository readerRepository;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "${lms.rabbitmq.queues.lendings:lms.readers.lendings.queue}")
    @Transactional
    public void onLendingEventMessage(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        DomainEventEnvelope<JsonNode> envelope = parseEnvelope(rawJson);
        handleLendingEvent(envelope);
    }

    @Transactional
    public boolean handleLendingEvent(DomainEventEnvelope<JsonNode> envelope) {
        if (envelope == null || envelope.getEventId() == null || envelope.getEventType() == null
                || envelope.getPayload() == null) {
            log.warn("[NOTIFICATION-CONSUMER] Ignoring malformed lending event envelope");
            return false;
        }

        if (!idempotencyService.tryClaimEvent(envelope.getEventId(), envelope.getEventType(), CONSUMER_NAME)) {
            return false;
        }

        JsonNode payload = envelope.getPayload();
        switch (envelope.getEventType()) {
            case "LendingCreated" -> handleLendingCreated(payload);
            case "LendingReturned" -> handleLendingReturned(payload);
            case "LendingOverdue" -> handleLendingOverdue(payload);
            default -> log.debug("[NOTIFICATION-CONSUMER] Unhandled event type '{}'", envelope.getEventType());
        }
        return true;
    }

    private void handleLendingCreated(JsonNode payload) {
        String lendingNumber = text(payload, "lendingNumber");
        String readerNumber = text(payload, "readerNumber");
        String bookTitle = text(payload, "bookTitle");
        String isbn = text(payload, "isbn");
        String limitDate = text(payload, "limitDate");

        ReaderContact contact = resolveLocalContact(readerNumber);
        String subject = "Lending Confirmation: " + bookTitle;
        String body = String.format(
                "Dear %s, your lending #%s of the book '%s' (ISBN: %s) has been registered. Due date for return: %s.",
                contact.name(), lendingNumber, bookTitle, isbn, limitDate);

        notificationSender.send(new NotificationRequest(
                readerNumber, contact.email(), contact.phone(), contact.name(), subject, body, "LENDING_CREATED"));
    }

    private void handleLendingReturned(JsonNode payload) {
        String lendingNumber = text(payload, "lendingNumber");
        String readerNumber = text(payload, "readerNumber");
        String bookTitle = text(payload, "bookTitle");
        String returnedDate = text(payload, "returnedDate");
        int daysDelayed = payload.path("daysDelayed").asInt(0);
        int fineValueInCents = payload.path("fineValueInCents").asInt(0);

        ReaderContact contact = resolveLocalContact(readerNumber);
        String subject = "Book Return Confirmation: " + bookTitle;
        String body;
        if (fineValueInCents > 0) {
            body = String.format(Locale.US,
                    "Dear %s, your lending #%s of '%s' has been returned with %d day(s) delay. Associated fine: %.2f EUR.",
                    contact.name(), lendingNumber, bookTitle, daysDelayed, fineValueInCents / 100.0);
        } else {
            body = String.format("Dear %s, your lending #%s of '%s' has been successfully returned on %s. Thank you!",
                    contact.name(), lendingNumber, bookTitle, returnedDate);
        }

        notificationSender.send(new NotificationRequest(
                readerNumber, contact.email(), contact.phone(), contact.name(), subject, body, "LENDING_RETURNED"));
    }

    private void handleLendingOverdue(JsonNode payload) {
        String lendingNumber = text(payload, "lendingNumber");
        String readerNumber = text(payload, "readerNumber");
        String bookTitle = text(payload, "bookTitle");
        String limitDate = text(payload, "limitDate");
        int daysOverdue = payload.path("daysOverdue").asInt(0);
        int fineValueInCents = payload.path("fineValueInCents").asInt(0);

        ReaderContact contact = resolveLocalContact(readerNumber);
        String subject = "OVERDUE NOTICE: " + bookTitle;
        String body = String.format(Locale.US,
                "Dear %s, lending #%s of '%s' is overdue by %d day(s) (limit date was %s). Current accumulated fine: %.2f EUR. Please return the book as soon as possible.",
                contact.name(), lendingNumber, bookTitle, daysOverdue, limitDate, fineValueInCents / 100.0);

        notificationSender.send(new NotificationRequest(
                readerNumber, contact.email(), contact.phone(), contact.name(), subject, body, "LENDING_OVERDUE"));
    }

    private ReaderContact resolveLocalContact(String readerNumber) {
        Optional<ReaderDetails> readerOpt = readerRepository.findByReaderNumber(readerNumber);
        String email = readerOpt.map(ReaderDetails::getUsername).orElse(null);
        String phone = readerOpt.map(ReaderDetails::getPhoneNumber).orElse(null);
        String name = readerOpt.map(ReaderDetails::getFullName).orElse("Reader");
        return new ReaderContact(email, phone, name);
    }

    private DomainEventEnvelope<JsonNode> parseEnvelope(String rawJson) {
        try {
            return objectMapper.readValue(rawJson, new TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to deserialize lending event envelope", ex);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : "";
    }

    private record ReaderContact(String email, String phone, String name) {
    }
}
