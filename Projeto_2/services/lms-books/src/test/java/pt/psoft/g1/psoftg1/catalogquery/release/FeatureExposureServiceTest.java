package pt.psoft.g1.psoftg1.catalogquery.release;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import pt.psoft.g1.psoftg1.MutableClock;
import pt.psoft.g1.psoftg1.catalogquery.model.FeatureReleaseDocument;
import pt.psoft.g1.psoftg1.shared.release.Cohort;
import pt.psoft.g1.psoftg1.shared.release.Features;

/**
 * The exposure decision of a query replica (ISSUE-22 / #51): the release is read at most once per TTL, a MongoDB
 * failure keeps the last release read (never exposing more), and every decision is counted per cohort.
 */
class FeatureExposureServiceTest {

    private static final Duration TTL = Duration.ofSeconds(2);

    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-28T10:00:00Z"));
    private final FeatureExposureService service = new FeatureExposureService(mongo, metrics, TTL, clock);

    @Test
    void theReleaseIsReadAtMostOncePerTtl() {
        when(mongo.findById(Features.RELATED_BOOKS, FeatureReleaseDocument.class)).thenReturn(release("INTERNAL", 1L),
                release("BETA", 2L));

        assertThat(service.decide(Features.RELATED_BOOKS, user("joao@gmail.com")).exposed()).isFalse();
        clock.advance(TTL.minusMillis(1));
        assertThat(service.decide(Features.RELATED_BOOKS, user("joao@gmail.com")).exposed()).as("cached").isFalse();
        verify(mongo, times(1)).findById(Features.RELATED_BOOKS, FeatureReleaseDocument.class);

        clock.advance(Duration.ofMillis(1));
        assertThat(service.decide(Features.RELATED_BOOKS, user("joao@gmail.com")).exposed()).isTrue();
        verify(mongo, times(2)).findById(Features.RELATED_BOOKS, FeatureReleaseDocument.class);
    }

    @Test
    void aMongoFailureKeepsTheLastReleaseAndWithoutOneTheErrorGoesUp() {
        when(mongo.findById(Features.RELATED_BOOKS, FeatureReleaseDocument.class)).thenReturn(release("BETA", 1L))
                .thenThrow(new DataAccessResourceFailureException("mongo down"));

        assertThat(service.decide(Features.RELATED_BOOKS, user("joao@gmail.com")).exposed()).isTrue();
        clock.advance(TTL);
        assertThat(service.decide(Features.RELATED_BOOKS, user("joao@gmail.com")).version()).isEqualTo(1L);
        assertThat(service.decide(Features.RELATED_BOOKS, user("pedro@gmail.com")).exposed()).isFalse();

        FeatureExposureService cold = new FeatureExposureService(mongo, metrics, TTL, clock);
        assertThatThrownBy(() -> cold.decide(Features.RELATED_BOOKS, user("joao@gmail.com")))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void neverReleasedOrUnknownStagesAreHiddenAndEveryDecisionIsCounted() {
        when(mongo.findById(Features.RELATED_BOOKS, FeatureReleaseDocument.class)).thenReturn(null,
                release("SOMETHING_NEWER", 4L));

        // never released: no audience either, so even an internal user is just a hidden public user
        assertThat(service.decide(Features.RELATED_BOOKS, user("maria@gmail.com")).cohort()).isEqualTo(Cohort.PUBLIC);
        clock.advance(TTL);
        assertThat(service.decide(Features.RELATED_BOOKS, user("maria@gmail.com")).cohort())
                .isEqualTo(Cohort.INTERNAL);
        assertThat(service.decide(Features.RELATED_BOOKS, user("maria@gmail.com")).exposed()).isFalse();
        assertThat(service.decide(Features.RELATED_BOOKS, null).cohort()).isEqualTo(Cohort.PUBLIC);

        assertThat(metrics.get("lms.feature.decisions").tags("cohort", "internal", "decision", "hidden").counter()
                .count()).isEqualTo(2);
        assertThat(metrics.get("lms.feature.decisions").tags("cohort", "public", "decision", "hidden").counter()
                .count()).isEqualTo(2);
        assertThat(metrics.find("lms.feature.decisions").tags("decision", "exposed").counter()).isNull();
        assertThat(service.release(Features.RELATED_BOOKS)).map(FeatureReleaseDocument::getVersion).contains(4L);
    }

    private static FeatureReleaseDocument release(String stage, long version) {
        FeatureReleaseDocument release = new FeatureReleaseDocument();
        release.setFeature(Features.RELATED_BOOKS);
        release.setStage(stage);
        release.setInternalUsers(List.of("maria@gmail.com"));
        release.setBetaUsers(List.of("joao@gmail.com"));
        release.setVersion(version);
        return release;
    }

    private static Authentication user(String username) {
        return new TestingAuthenticationToken(username, null, "ROLE_READER");
    }
}
