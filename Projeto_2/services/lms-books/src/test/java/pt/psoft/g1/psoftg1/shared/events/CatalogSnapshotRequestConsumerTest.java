package pt.psoft.g1.psoftg1.shared.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import pt.psoft.g1.psoftg1.MutableClock;
import pt.psoft.g1.psoftg1.TestData;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope;
import pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Requests of several query replicas after the same failure lead to one republication per window. */
class CatalogSnapshotRequestConsumerTest {

    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json().build();
    private final CatalogSnapshotService snapshotService = mock(CatalogSnapshotService.class);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-27T10:00:00Z"));
    private final CatalogSnapshotRequestConsumer consumer = new CatalogSnapshotRequestConsumer(
            new DomainEventParser(objectMapper), snapshotService, Duration.ofSeconds(30), clock);

    @Test
    void requestsWithinTheWindowAreCoalesced() {
        assertThat(consumer.handle(request())).isTrue();
        clock.advance(Duration.ofSeconds(29));
        assertThat(consumer.handle(request())).isTrue();
        verify(snapshotService, times(1)).republishAll();

        clock.advance(Duration.ofSeconds(1));
        consumer.handle(request());
        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void aSnapshotThatFailedIsNotCoalesced() {
        when(snapshotService.republishAll()).thenThrow(new IllegalStateException("database down"))
                .thenReturn(new CatalogSnapshotService.Snapshot(0, 0, 0, 0));

        assertThatThrownBy(() -> consumer.handle(request())).isInstanceOf(IllegalStateException.class);
        consumer.handle(request());

        verify(snapshotService, times(2)).republishAll();
    }

    @Test
    void otherEventsDoNotRepublish() {
        assertThat(consumer.handle(TestData.event("SomethingElse", "lms-books-query", null,
                JsonNodeFactory.instance.objectNode()))).isFalse();
        verify(snapshotService, never()).republishAll();
    }

    private static DomainEventEnvelope<?> request() {
        return TestData.event(CatalogEvents.CATALOG_SNAPSHOT_REQUESTED, "lms-books-query", null,
                JsonNodeFactory.instance.objectNode().put("reason", "READ_MODEL_RECOVERED"));
    }
}
