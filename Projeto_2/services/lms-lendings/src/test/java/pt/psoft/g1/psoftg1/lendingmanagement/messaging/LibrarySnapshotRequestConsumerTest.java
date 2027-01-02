package pt.psoft.g1.psoftg1.lendingmanagement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.MutableClock;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingHistoryService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LibrarySnapshotRequestConsumerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    private final LendingHistoryService historyService = mock(LendingHistoryService.class);
    private final MutableClock clock = new MutableClock(TODAY);
    private final LibrarySnapshotRequestConsumer consumer = new LibrarySnapshotRequestConsumer(
            new DomainEventParser(new ObjectMapper().findAndRegisterModules()), historyService,
            Duration.ofSeconds(30), clock);

    @Test
    void requestsOfSeveralReplicasAreServedOnce() {
        request("LibrarySnapshotRequested");
        request("LibrarySnapshotRequested");
        verify(historyService, times(1)).publishAll();

        clock.set(TODAY.plusDays(1));
        request("LibrarySnapshotRequested");
        verify(historyService, times(2)).publishAll();
    }

    @Test
    void aFailedPublicationIsNotCoalescedWhenItIsRetried() {
        when(historyService.publishAll()).thenThrow(new IllegalStateException("database down")).thenReturn(1);

        assertThatThrownBy(() -> request("LibrarySnapshotRequested")).isInstanceOf(IllegalStateException.class);
        request("LibrarySnapshotRequested");

        verify(historyService, times(2)).publishAll();
    }

    @Test
    void aBacklogOfOldRequestsIsServedOnceEvenWhenThePublicationIsSlow() {
        Instant start = clock.instant();
        requestOf(start.minusSeconds(600));
        verify(historyService, times(1)).publishAll();

        clock.set(TODAY.plusDays(1));
        requestOf(start.minusSeconds(300));
        requestOf(start);
        verify(historyService, times(1)).publishAll();

        requestOf(start.plusMillis(1));
        verify(historyService, times(2)).publishAll();
    }

    @Test
    void anOldRequestIsStillServedWhenItsPublicationFailed() {
        Instant start = clock.instant();
        when(historyService.publishAll()).thenThrow(new IllegalStateException("database down")).thenReturn(1);

        assertThatThrownBy(() -> requestOf(start.minusSeconds(600))).isInstanceOf(IllegalStateException.class);
        requestOf(start.minusSeconds(600));

        verify(historyService, times(2)).publishAll();
    }

    @Test
    void otherEventsAreIgnored() {
        request("CatalogSnapshotRequested");
        verifyNoInteractions(historyService);
    }

    private void requestOf(Instant occurredAt) {
        consumer.onSnapshotRequest(String.format("{\"eventId\":\"%s\",\"eventType\":\"LibrarySnapshotRequested\","
                + "\"occurredAt\":\"%s\",\"payload\":{\"reason\":\"EMPTY_READ_MODEL\"}}",
                UUID.randomUUID(), occurredAt));
    }

    private void request(String eventType) {
        consumer.onSnapshotRequest(String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\","
                + "\"payload\":{\"reason\":\"EMPTY\"}}", UUID.randomUUID(), eventType));
    }
}
