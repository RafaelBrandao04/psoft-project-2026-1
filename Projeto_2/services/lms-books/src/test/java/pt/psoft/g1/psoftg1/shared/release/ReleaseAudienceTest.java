package pt.psoft.g1.psoftg1.shared.release;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Who sees a feature in each stage of the beta release (ISSUE-22 / #51): the whole matrix of stage and cohort, the
 * precedence of the internal audience over the beta one, and how the user is read from the JWT of lms-authnusers.
 */
class ReleaseAudienceTest {

    private static final List<String> INTERNAL = List.of("maria@gmail.com", "staff@lms.pt");
    private static final List<String> BETA = List.of("joao@gmail.com", "staff@lms.pt");

    @ParameterizedTest(name = "{0} exposes internal={1} beta={2} public={3}")
    @CsvSource({ "OFF,false,false,false", "INTERNAL,true,false,false", "BETA,true,true,false",
            "GENERAL,true,true,true" })
    void eachStageExposesItsCohortsAndOnlyThem(ReleaseStage stage, boolean internal, boolean beta,
            boolean everyone) {
        assertThat(stage.exposes(Cohort.INTERNAL)).isEqualTo(internal);
        assertThat(stage.exposes(Cohort.BETA)).isEqualTo(beta);
        assertThat(stage.exposes(Cohort.PUBLIC)).isEqualTo(everyone);
    }

    @Test
    void theCohortComesFromTheExplicitListsWithInternalBeforeBeta() {
        assertThat(Cohort.of("maria@gmail.com", INTERNAL, BETA)).isEqualTo(Cohort.INTERNAL);
        assertThat(Cohort.of("staff@lms.pt", INTERNAL, BETA)).as("in both lists").isEqualTo(Cohort.INTERNAL);
        assertThat(Cohort.of("joao@gmail.com", INTERNAL, BETA)).isEqualTo(Cohort.BETA);
        assertThat(Cohort.of("  JOAO@Gmail.com ", INTERNAL, BETA)).as("normalised").isEqualTo(Cohort.BETA);
        assertThat(Cohort.of("pedro@gmail.com", INTERNAL, BETA)).isEqualTo(Cohort.PUBLIC);
        assertThat(Cohort.of(null, INTERNAL, BETA)).isEqualTo(Cohort.PUBLIC);
        assertThat(Cohort.of(" ", INTERNAL, BETA)).isEqualTo(Cohort.PUBLIC);
        assertThat(Cohort.normalise(" ")).as("a blank name is no user").isNull();
        assertThat(Cohort.of("maria@gmail.com", null, null)).isEqualTo(Cohort.PUBLIC);
        assertThat(Cohort.BETA.label()).isEqualTo("beta");
    }

    @Test
    void theDecisionUsesTheCohortAndTheStageAndANullStageIsOff() {
        ExposureDecision beta = ExposureDecision.of(Features.RELATED_BOOKS, "joao@gmail.com", ReleaseStage.BETA,
                INTERNAL, BETA, 3L);
        assertThat(beta.exposed()).isTrue();
        assertThat(beta.cohort()).isEqualTo(Cohort.BETA);
        assertThat(beta.version()).isEqualTo(3L);
        assertThat(beta.decisionLabel()).isEqualTo("exposed");

        ExposureDecision internalOnly = ExposureDecision.of(Features.RELATED_BOOKS, "joao@gmail.com",
                ReleaseStage.INTERNAL, INTERNAL, BETA, 4L);
        assertThat(internalOnly.exposed()).isFalse();
        assertThat(internalOnly.decisionLabel()).isEqualTo("hidden");

        ExposureDecision noStage = ExposureDecision.of(Features.RELATED_BOOKS, "maria@gmail.com", null, INTERNAL,
                BETA, null);
        assertThat(noStage.stage()).isEqualTo(ReleaseStage.OFF);
        assertThat(noStage.exposed()).isFalse();
    }

    @Test
    void theUserIsTheUsernameInTheSubjectOfTheJwt() {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "none"),
                Map.of("sub", "42,Maria@Gmail.com"));
        assertThat(Features.userOf(new JwtAuthenticationToken(jwt, List.of()))).isEqualTo("maria@gmail.com");

        TestingAuthenticationToken plain = new TestingAuthenticationToken("joao@gmail.com", null, "ROLE_READER");
        assertThat(Features.userOf(plain)).isEqualTo("joao@gmail.com");
        assertThat(Features.userOf(null)).isNull();
        TestingAuthenticationToken withoutId = new TestingAuthenticationToken(",joao@gmail.com", null, "ROLE_READER");
        assertThat(Features.userOf(withoutId)).as("empty id").isEqualTo("joao@gmail.com");
        assertThat(Features.userOf(new UsernamePasswordAuthenticationToken("pedro@gmail.com", null))).as(
                "not authenticated").isNull();
    }
}
