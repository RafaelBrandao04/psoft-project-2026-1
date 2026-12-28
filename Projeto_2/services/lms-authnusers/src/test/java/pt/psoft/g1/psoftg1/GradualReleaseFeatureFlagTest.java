package pt.psoft.g1.psoftg1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlag;
import pt.psoft.g1.psoftg1.featureflags.model.RolloutBucket;
import pt.psoft.g1.psoftg1.featureflags.repositories.FeatureFlagRepository;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagInvalidationListener;
import pt.psoft.g1.psoftg1.featureflags.services.FeatureFlagService;
import pt.psoft.g1.psoftg1.usermanagement.model.Librarian;
import pt.psoft.g1.psoftg1.usermanagement.model.Reader;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability
class GradualReleaseFeatureFlagTest {

    private static final String FLAG_KEY = FeatureFlagService.ENHANCED_ACCOUNT_PROFILE;
    private static final String TEST_PASS = "StrongPass1!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FeatureFlagRepository featureFlagRepository;

    @Autowired
    private FeatureFlagService featureFlagService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private FeatureFlagInvalidationListener invalidationListener;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    private String librarianToken;
    private String readerToken;
    private Long readerId;

    @BeforeEach
    void setUp() throws Exception {
        featureFlagService.ensureDefaultFlags();
        featureFlagService.updateFlag(FLAG_KEY, true, 0, "test-setup", "reset-dark-0pct");
        reset(rabbitTemplate);

        final String suffix = UUID.randomUUID().toString().substring(0, 8);
        final String librarianEmail = "lib.ff." + suffix + "@mail.com";
        final String readerEmail = "reader.ff." + suffix + "@mail.com";

        userRepository.save(Librarian.newLibrarian(librarianEmail, TEST_PASS, "Lib Tester"));
        final User reader = userRepository.save(Reader.newReader(readerEmail, TEST_PASS, "Reader Tester"));
        readerId = reader.getId();

        librarianToken = login(librarianEmail, TEST_PASS);
        readerToken = login(readerEmail, TEST_PASS);
    }

    @Test
    void defaultFlagStartsDarkAndAdminEndpointsEnforceRbacAndValidation() throws Exception {
        // Unauthenticated requests are rejected
        mockMvc.perform(get("/api/admin/feature-flags"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        // READER cannot manage feature flags
        mockMvc.perform(get("/api/admin/feature-flags")
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + readerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"rolloutPercentage\":50,\"reason\":\"unauthorized\"}"))
                .andExpect(status().isForbidden());

        // LIBRARIAN sees seeded dark state (0%)
        mockMvc.perform(get("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagKey").value(FLAG_KEY))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.rolloutPercentage").value(0))
                .andExpect(jsonPath("$.servedBy").isNotEmpty());

        // Validation errors and unknown flag
        mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"rolloutPercentage\":-1,\"reason\":\"invalid\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"rolloutPercentage\":101,\"reason\":\"invalid\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/admin/feature-flags/non-existent-flag")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/feature-flags/non-existent-flag/evaluate")
                        .header("Authorization", "Bearer " + librarianToken)
                        .param("subject", String.valueOf(readerId)))
                .andExpect(status().isNotFound());

        final String metricsBefore = mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        mockMvc.perform(get("/api/admin/feature-flags/" + FLAG_KEY + "/evaluate")
                        .header("Authorization", "Bearer " + librarianToken)
                        .param("subject", String.valueOf(readerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagKey").value(FLAG_KEY))
                .andExpect(jsonPath("$.active").value(false));
        final String metricsAfter = mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(
                extractFlagEvalTotal(metricsBefore),
                extractFlagEvalTotal(metricsAfter),
                "diagnostic /evaluate must not increment production feature_flag_evaluations_total");
    }

    @Test
    void replicaSeedingWhileAnotherHasNotCommittedYetKeepsTheExistingFlag() throws Exception {
        featureFlagRepository.deleteById(FLAG_KEY);
        final ExecutorService otherReplica = Executors.newSingleThreadExecutor();
        try {
            final Future<?> seeding = transactionTemplate.execute(status -> {
                featureFlagRepository.saveAndFlush(
                        FeatureFlag.create(FLAG_KEY, true, 25, "seeded first", "replica-1", "race"));
                final Future<?> started = otherReplica.submit(featureFlagService::ensureDefaultFlags);
                // Keeps the row uncommitted while the other replica tries to insert the same key
                assertThrows(TimeoutException.class, () -> started.get(300, TimeUnit.MILLISECONDS));
                return started;
            });
            assertNotNull(seeding);
            seeding.get(10, TimeUnit.SECONDS);
        } finally {
            otherReplica.shutdownNow();
        }

        final FeatureFlag flag = featureFlagRepository.findById(FLAG_KEY).orElseThrow();
        assertEquals("replica-1", flag.getUpdatedBy());
        assertEquals(25, flag.getRolloutPercentage());
    }

    @Test
    void disabledAccountReceivesForbiddenOnGetOwnAccount() throws Exception {
        final String suffix = UUID.randomUUID().toString().substring(0, 8);
        final String email = "disabled.ff." + suffix + "@mail.com";
        final User user = userRepository.save(Reader.newReader(email, TEST_PASS, "Disabled User"));
        final String token = login(email, TEST_PASS);

        user.setEnabled(false);
        userRepository.save(user);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void gradualRolloutStepsMonotonicallyAcrossCohortAndSupportsRollbackAndKillSwitch() throws Exception {
        final int cohortSize = 20;
        final List<CohortUser> cohort = new ArrayList<>(cohortSize);
        final String runTag = UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < cohortSize; i++) {
            final String email = "cohort." + runTag + "." + i + "@mail.com";
            final User saved = userRepository.save(Reader.newReader(email, TEST_PASS, "Cohort User " + i));
            final String token = login(email, TEST_PASS);
            cohort.add(new CohortUser(saved.getId(), token));
        }

        final int[] stages = { 0, 10, 25, 50, 100 };
        Set<Long> previousIncluded = Set.of();

        for (final int pct : stages) {
            reset(rabbitTemplate);
            mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                            .header("Authorization", "Bearer " + librarianToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"enabled\":true,\"rolloutPercentage\":" + pct
                                    + ",\"reason\":\"stage-" + pct + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rolloutPercentage").value(pct));

            // Broadcast invalidation sent to fanout exchange for other replicas
            verify(rabbitTemplate).convertAndSend(
                    eq("lms.feature-flags.fanout"),
                    eq(""),
                    eq(FLAG_KEY));

            final Set<Long> currentIncluded = new HashSet<>();
            for (final CohortUser member : cohort) {
                final int expectedBucket = RolloutBucket.compute(FLAG_KEY, String.valueOf(member.id()));
                final boolean expectedActive = expectedBucket < pct;

                final MvcResult result = mockMvc.perform(get("/api/users/me")
                                .header("Authorization", "Bearer " + member.token()))
                        .andExpect(status().isOk())
                        .andExpect(header().string("X-Feature-Flag", FLAG_KEY))
                        .andExpect(header().string("X-Feature-Enabled", Boolean.toString(expectedActive)))
                        .andExpect(header().string("X-Feature-Rollout-Percentage", Integer.toString(pct)))
                        .andExpect(header().string("X-Feature-Bucket", Integer.toString(expectedBucket)))
                        .andExpect(header().exists("X-Served-By"))
                        .andExpect(jsonPath("$.profileVersion").value(expectedActive ? "v2" : "v1"))
                        .andReturn();

                final String body = result.getResponse().getContentAsString();
                if (expectedActive) {
                    assertTrue(body.contains("\"accountSummary\""), "v2 response must include accountSummary");
                    assertTrue(body.contains("ROLE_READER") || body.contains("READER"));
                    currentIncluded.add(member.id());
                } else {
                    assertFalse(body.contains("\"accountSummary\""), "v1 response must omit accountSummary");
                }
            }

            assertTrue(currentIncluded.containsAll(previousIncluded),
                    "monotonicity broken when advancing to " + pct + "%");
            previousIncluded = currentIncluded;
        }

        assertEquals(cohortSize, previousIncluded.size());

        // Kill switch at 100% immediately reverts everyone to v1
        mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false,\"rolloutPercentage\":100,\"reason\":\"kill-switch\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        for (final CohortUser member : cohort) {
            mockMvc.perform(get("/api/users/me")
                            .header("Authorization", "Bearer " + member.token()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-Feature-Enabled", "false"))
                    .andExpect(jsonPath("$.profileVersion").value("v1"))
                    .andExpect(jsonPath("$.accountSummary").doesNotExist());
        }

        // Rollback percentage to 0% with enabled=true keeps everyone on v1
        mockMvc.perform(put("/api/admin/feature-flags/" + FLAG_KEY)
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"rolloutPercentage\":0,\"reason\":\"rollback-0\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Feature-Enabled", "false"))
                .andExpect(jsonPath("$.profileVersion").value("v1"));

        // Prometheus metrics exposed
        final String metrics = mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(metrics.contains("feature_flag_evaluations_total"));
        assertTrue(metrics.contains("feature_flag_rollout_percentage"));
    }

    @Test
    void sharedDatabaseUpdateIsVisibleAfterFanoutInvalidation() throws Exception {
        // Warm local cache at 0%
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Feature-Enabled", "false"))
                .andExpect(jsonPath("$.profileVersion").value("v1"));

        // Simulate another replica updating the shared PostgreSQL row directly
        final FeatureFlag persisted = featureFlagRepository.findById(FLAG_KEY).orElseThrow();
        persisted.updateRollout(true, 100, "replica-2", "simulated-remote-update");
        featureFlagRepository.saveAndFlush(persisted);

        // Simulate fanout invalidation message arriving on this replica
        invalidationListener.onFlagUpdated(FLAG_KEY);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + readerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Feature-Enabled", "true"))
                .andExpect(header().string("X-Feature-Rollout-Percentage", "100"))
                .andExpect(jsonPath("$.profileVersion").value("v2"))
                .andExpect(jsonPath("$.accountSummary.enabled").value(true));
    }

    private String login(final String username, final String password) throws Exception {
        final MvcResult result = mockMvc.perform(post("/api/public/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        final String token = result.getResponse().getHeader("Authorization");
        assertNotNull(token, "login response must return Authorization header");
        return token;
    }

    private static double extractFlagEvalTotal(final String prometheusText) {
        double total = 0.0;
        for (final String line : prometheusText.split("\\R")) {
            if (line.startsWith("feature_flag_evaluations_total{")) {
                final int spaceIdx = line.lastIndexOf(' ');
                if (spaceIdx > 0) {
                    total += Double.parseDouble(line.substring(spaceIdx + 1).trim());
                }
            }
        }
        return total;
    }

    private record CohortUser(Long id, String token) {
    }
}
