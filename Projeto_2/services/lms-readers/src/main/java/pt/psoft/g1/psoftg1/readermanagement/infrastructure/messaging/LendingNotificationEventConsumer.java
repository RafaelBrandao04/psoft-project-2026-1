package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderLending;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationSender;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderLendingService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;
import pt.psoft.g1.psoftg1.shared.outbox.IdempotentEventProcessor;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * RabbitMQ event consumer replacing the P1 in-process LendingNotificationListener (ISSUE-04 / ISSUE-08).
 * Consumes LendingCreated, LendingReturned, and LendingOverdue idempotently via processed_events
 * and resolves reader contact info locally from readers_1 (Database-per-Service). The same events, plus LendingRenewed,
 * keep the local copy of the lendings that answers top5, top5ByGenre and {year}/{seq}/lendings (TM-05).
 * [TODO(#39)] Validate live integration once lms-lendings (ISSUE-10) publishes these events.
 */
@Component
@RequiredArgsConstructor
public class LendingNotificationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(LendingNotificationEventConsumer.class);
    private static final String CONSUMER_NAME = "lms-readers.lending-notifications";

    private final NotificationSender notificationSender;
    private final ReaderRepository readerRepository;
    private final ReaderLendingService readerLendingService;
    private final IdempotentEventProcessor eventProcessor;
    private final DomainEventParser eventParser;

    @RabbitListener(queues = "${lms.rabbitmq.queues.lendings:lms.readers.lendings.queue}")
    public void onLendingEventMessage(String rawJson) {
        handleLendingEvent(eventParser.parse(rawJson));
    }

    public boolean handleLendingEvent(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        return eventProcessor.process(envelope, CONSUMER_NAME, () -> {
            // The copy goes first: if it fails, the retry does not send the notification twice.
            updateLocalCopy(envelope);
            switch (envelope.getEventType()) {
                case "LendingCreated" -> handleLendingCreated(payload);
                case "LendingReturned" -> handleLendingReturned(payload);
                case "LendingOverdue" -> handleLendingOverdue(payload);
                case "LendingRenewed" -> log.debug("[NOTIFICATION-CONSUMER] Renewals are not notified, as in P1");
                default -> log.debug("[NOTIFICATION-CONSUMER] Unhandled event type '{}'", envelope.getEventType());
            }
        });
    }

    private void updateLocalCopy(DomainEventEnvelope<JsonNode> envelope) {
        JsonNode payload = envelope.getPayload();
        Consumer<ReaderLending> change = switch (envelope.getEventType()) {
            case "LendingCreated" -> lending -> lending.registerCreation(
                    text(payload, "bookTitle"), text(payload, "isbn"), text(payload, "genre"), startDate(envelope),
                    date(payload, "limitDate"),
                    payload.hasNonNull("finePerDayInCents") ? payload.get("finePerDayInCents").asInt() : null);
            case "LendingRenewed" -> lending -> lending.extendLimitTo(date(payload, "limitDate"));
            case "LendingReturned" -> lending -> {
                LocalDate returned = date(payload, "returnedDate");
                if (returned == null) {
                    throw new IllegalArgumentException("LendingReturned requires returnedDate");
                }
                lending.registerReturn(returned);
                lending.learnDailyFine(payload.path("fineValueInCents").asInt(0), payload.path("daysDelayed").asInt(0));
            };
            case "LendingOverdue" -> lending -> {
                lending.extendLimitTo(date(payload, "limitDate"));
                lending.learnDailyFine(payload.path("fineValueInCents").asInt(0), payload.path("daysOverdue").asInt(0));
            };
            default -> null;
        };
        if (change != null) {
            readerLendingService.apply(text(payload, "lendingNumber"), text(payload, "readerNumber"), change);
        }
    }

    /** startDate is optional in LendingCreated: without it, the lending started when the event occurred. */
    private static LocalDate startDate(DomainEventEnvelope<JsonNode> envelope) {
        LocalDate startDate = date(envelope.getPayload(), "startDate");
        if (startDate != null) {
            return startDate;
        }
        if (envelope.getOccurredAt() == null) {
            throw new IllegalArgumentException("LendingCreated requires startDate or occurredAt");
        }
        return LocalDate.ofInstant(envelope.getOccurredAt(), ZoneOffset.UTC);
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

    private static LocalDate date(JsonNode node, String field) {
        return DomainEventParser.date(node, field);
    }

    private static String text(JsonNode node, String field) {
        return DomainEventParser.text(node, field);
    }

    private record ReaderContact(String email, String phone, String name) {
    }
}
