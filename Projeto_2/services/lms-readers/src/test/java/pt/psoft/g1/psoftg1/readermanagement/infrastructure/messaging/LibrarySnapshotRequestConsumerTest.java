package pt.psoft.g1.psoftg1.readermanagement.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderSnapshotService;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LibrarySnapshotRequestConsumerTest {

    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");

    private final ReaderSnapshotService snapshotService = mock(ReaderSnapshotService.class);
    private final Clock clock = mock(Clock.class);
    private final LibrarySnapshotRequestConsumer consumer = new LibrarySnapshotRequestConsumer(
            new DomainEventParser(new ObjectMapper().findAndRegisterModules()), snapshotService,
            Duration.ofSeconds(30), clock);

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    @Test
    void requestsOfSeveralReplicasAreServedOnce() {
        request("LibrarySnapshotRequested");
        request("LibrarySnapshotRequested");
        verify(snapshotService, times(1)).republishAll();

        when(clock.instant()).thenReturn(NOW.plusSeconds(30));
        request("LibrarySnapshotRequested");
        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void aFailedPublicationIsNotCoalescedWhenItIsRetried() {
        when(snapshotService.republishAll()).thenThrow(new IllegalStateException("database down")).thenReturn(1);

        assertThatThrownBy(() -> request("LibrarySnapshotRequested")).isInstanceOf(IllegalStateException.class);
        request("LibrarySnapshotRequested");

        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void aBacklogOfOldRequestsIsServedOnceEvenWhenThePublicationIsSlow() {
        Instant start = NOW;
        requestOf(start.minusSeconds(600));
        verify(snapshotService, times(1)).republishAll();

        when(clock.instant()).thenReturn(NOW.plusSeconds(86400));
        requestOf(start.minusSeconds(300));
        requestOf(start);
        verify(snapshotService, times(1)).republishAll();

        requestOf(start.plusMillis(1));
        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void anOldRequestIsStillServedWhenItsPublicationFailed() {
        Instant start = NOW;
        when(snapshotService.republishAll()).thenThrow(new IllegalStateException("database down")).thenReturn(1);

        assertThatThrownBy(() -> requestOf(start.minusSeconds(600))).isInstanceOf(IllegalStateException.class);
        requestOf(start.minusSeconds(600));

        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void otherEventsAreIgnored() {
        request("CatalogSnapshotRequested");
        verifyNoInteractions(snapshotService);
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
