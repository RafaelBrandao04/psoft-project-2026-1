package pt.psoft.g1.psoftg1.readermanagement.infrastructure.notifications;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import pt.psoft.g1.psoftg1.configuration.NotificationConfig;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.NotificationSender;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationConfigAndSenderTest {

    private NotificationRequest sampleRequest() {
        return new NotificationRequest(
                "2026/1",
                "ana@mail.com",
                "912345678",
                "Ana Silva",
                "Lending Confirmation: Os Maias",
                "Your lending has been registered.",
                "LENDING_CREATED");
    }

    @Test
    void resolvesConfiguredChannelsIndividuallyOrInCombinationAtSetupTime() {
        NotificationConfig config = new NotificationConfig();
        EmailNotificationSender email = new EmailNotificationSender();
        SmsNotificationSender sms = new SmsNotificationSender();
        WebhookNotificationSender webhook = new WebhookNotificationSender(WebClient.builder().build(), "");
        List<NotificationSender> all = List.of(email, sms, webhook);

        List<NotificationSender> emailOnly = config.resolveSenders(List.of("email"), all);
        assertEquals(1, emailOnly.size());
        assertEquals("email", emailOnly.get(0).getChannelName());

        List<NotificationSender> combo = config.resolveSenders(List.of("email", "webhook", "email", "unknown"), all);
        assertEquals(2, combo.size());
        assertEquals("email", combo.get(0).getChannelName());
        assertEquals("webhook", combo.get(1).getChannelName());
    }

    @Test
    void compositeSenderIsolatesFaultyChannelSoRemainingChannelsDeliver() {
        AtomicBoolean healthyCalled = new AtomicBoolean(false);
        NotificationSender faulty = new NotificationSender() {
            @Override
            public void send(NotificationRequest request) {
                throw new RuntimeException("Simulated SMTP outage");
            }

            @Override
            public String getChannelName() {
                return "faulty-smtp";
            }
        };
        NotificationSender healthy = new NotificationSender() {
            @Override
            public void send(NotificationRequest request) {
                healthyCalled.set(true);
            }

            @Override
            public String getChannelName() {
                return "healthy-sms";
            }
        };

        CompositeNotificationSender composite = new CompositeNotificationSender(List.of(faulty, healthy));
        composite.send(sampleRequest());

        assertTrue(healthyCalled.get());
        assertEquals("composite(faulty-smtp,healthy-sms)", composite.getChannelName());
        assertEquals(2, composite.getActiveChannelCount());
    }

    @Test
    void smsSenderTruncatesLongMessagesAndSimulatesWhenNoGatewayUrlConfigured() {
        SmsNotificationSender sms = new SmsNotificationSender();
        String longText = "A".repeat(220);
        String formatted = sms.formatSmsContent(longText);

        assertEquals(SmsNotificationSender.MAX_SMS_LENGTH, formatted.length());
        assertTrue(formatted.endsWith("..."));

        sms.send(sampleRequest());
        assertEquals(1, sms.getSentCount());
        assertEquals(0, sms.getFailureCount());
    }

    @Test
    void emailAndWebhookSendersWorkInSimulationModeAndSkipMissingEmail() {
        EmailNotificationSender email = new EmailNotificationSender();
        WebhookNotificationSender webhook = new WebhookNotificationSender(WebClient.builder().build(), "");

        email.send(sampleRequest());
        webhook.send(sampleRequest());
        assertEquals(1, email.getSentCount());
        assertEquals(1, webhook.getSentCount());

        NotificationRequest noEmail = new NotificationRequest(
                "2026/2", null, "912345678", "No Email", "Subj", "Body", "LENDING_CREATED");
        email.send(noEmail);
        assertEquals(1, email.getSentCount());
    }
}
