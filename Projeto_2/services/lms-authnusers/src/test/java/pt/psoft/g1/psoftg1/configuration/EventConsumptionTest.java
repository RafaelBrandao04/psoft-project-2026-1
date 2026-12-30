package pt.psoft.g1.psoftg1.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagInvalidationListener;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EventConsumptionTest {

    private final RabbitListenerEndpointRegistry registry = mock(RabbitListenerEndpointRegistry.class);
    private final DataSource dataSource = mock(DataSource.class);
    private final MessageListenerContainer container = mock(MessageListenerContainer.class);
    private final MessageListenerContainer flags = mock(MessageListenerContainer.class);
    private final EventConsumption consumption = new EventConsumption(registry, dataSource);

    @BeforeEach
    void runningContainers() {
        when(registry.getListenerContainerIds())
                .thenReturn(Set.of("events", FeatureFlagInvalidationListener.LISTENER_ID));
        when(registry.getListenerContainer("events")).thenReturn(container);
        when(registry.getListenerContainer(FeatureFlagInvalidationListener.LISTENER_ID)).thenReturn(flags);
        when(flags.isRunning()).thenReturn(true);
        when(container.isRunning()).thenReturn(true);
    }

    static Stream<Throwable> outages() {
        return Stream.of(
                new RuntimeException(new CannotCreateTransactionException("no connection")),
                new DataAccessResourceFailureException("connection lost"),
                new RuntimeException(new SQLTransientConnectionException("pool timeout")),
                new RuntimeException(new SQLException("connection failure", "08006")),
                new RuntimeException(new SQLException("terminated by the administrator", "57P01")),
                new RuntimeException(new SQLException("starting up", "57P03")));
    }

    @ParameterizedTest
    @MethodSource("outages")
    void aDatabaseOutOfReachIsAnOutage(Throwable failure) {
        assertThat(EventConsumption.isDatabaseOutage(failure)).isTrue();
    }

    static Stream<Throwable> failuresOfTheEvent() {
        return Stream.of(
                new IllegalArgumentException("malformed"),
                new OptimisticLockingFailureException("changed meanwhile"),
                new DataIntegrityViolationException("duplicate", new SQLException("unique", "23505")),
                new RuntimeException(new SQLException("query cancelled", "57014")),
                new RuntimeException(new SQLException("no state")));
    }

    @ParameterizedTest
    @MethodSource("failuresOfTheEvent")
    void otherFailuresAreNotAnOutage(Throwable failure) {
        assertThat(EventConsumption.isDatabaseOutage(failure)).isFalse();
    }

    @Test
    void whileConsumingTheDatabaseIsNotChecked() {
        consumption.resumeWhenTheDatabaseAnswers();
        verifyNoInteractions(dataSource);
    }

    @Test
    void severalFailuresStopEachContainerOnce() {
        consumption.pause();
        consumption.pause();
        verify(container, times(1)).stop(any(Runnable.class));
    }

    @Test
    void theInvalidationOfTheFeatureFlagsGoesOn() {
        consumption.pause();
        verify(flags, never()).stop(any(Runnable.class));
    }

    @Test
    void consumesAgainOnlyWhenTheDatabaseAnswersAndTheStopHasFinished() throws SQLException {
        Connection connection = mock(Connection.class);
        when(connection.isValid(anyInt())).thenReturn(true);
        consumption.pause();
        ArgumentCaptor<Runnable> stopFinished = ArgumentCaptor.forClass(Runnable.class);
        verify(container).stop(stopFinished.capture());

        when(dataSource.getConnection()).thenThrow(new SQLException("down"));
        consumption.resumeWhenTheDatabaseAnswers();
        verify(container, never()).start();

        reset(dataSource);
        when(dataSource.getConnection()).thenReturn(connection);
        when(container.isRunning()).thenReturn(false);
        consumption.resumeWhenTheDatabaseAnswers();
        verify(container, never()).start();

        stopFinished.getValue().run();
        consumption.resumeWhenTheDatabaseAnswers();
        verify(container).start();

        consumption.resumeWhenTheDatabaseAnswers();
        verify(container, times(1)).start();
        verify(connection, times(2)).close();
    }
}
