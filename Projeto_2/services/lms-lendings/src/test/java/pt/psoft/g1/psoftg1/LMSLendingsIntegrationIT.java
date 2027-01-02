package pt.psoft.g1.psoftg1;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import io.micrometer.core.instrument.MeterRegistry;
import pt.psoft.g1.psoftg1.experiments.model.Exposure;
import pt.psoft.g1.psoftg1.experiments.repositories.ExperimentRunRepository;
import pt.psoft.g1.psoftg1.experiments.repositories.ExposureRepository;
import pt.psoft.g1.psoftg1.features.repositories.FeatureChangeRepository;
import pt.psoft.g1.psoftg1.features.repositories.FeatureSwitchRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.messaging.LendingSagaEventsConsumer;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingOutcome;
import pt.psoft.g1.psoftg1.lendingmanagement.model.LendingPolicySetting;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.BookCopyLossRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingPolicySettingRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;
import pt.psoft.g1.psoftg1.lendingmanagement.services.BookCopyLossService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingEventPublisher;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingHistoryService;
import pt.psoft.g1.psoftg1.lendingmanagement.services.LendingService;
import pt.psoft.g1.psoftg1.replicas.messaging.ReplicaEventsConsumer;
import pt.psoft.g1.psoftg1.replicas.repositories.BookCopyReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.BookReplicaRepository;
import pt.psoft.g1.psoftg1.replicas.repositories.ReaderReplicaRepository;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;
import pt.psoft.g1.psoftg1.shared.outbox.ProcessedEventRepository;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * lms-lendings end to end inside the service: the replicas are fed through the real consumers, the API is called with
 * JWTs signed like lms-authnusers does, and the events are read from the outbox (no RabbitMQ needed).
 */
@SpringBootTest
@AutoConfigureMockMvc
class LMSLendingsIntegrationIT {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    static final String ISBN = "9782826012092";
    static final String COPY_1 = "COPY-9782826012092-01";
    static final String COPY_2 = "COPY-9782826012092-02";
    static final String READER = "2026/4";
    static final String READER_USER = "reader4@mail.com";
    static final String OTHER_READER = "2026/5";
    static final String OTHER_USER = "reader5@mail.com";

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(TODAY);
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MutableClock clock;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ReplicaEventsConsumer replicaConsumer;
    /** Of the same context as the consumers: the nested classes get another one. */
    @Autowired
    private PlatformTransactionManager consumerTransactions;
    @Autowired
    private LendingSagaEventsConsumer sagaConsumer;
    @Autowired
    private LendingService lendingService;
    @Autowired
    private BookCopyLossService lossService;
    @Autowired
    private BookCopyLossRepository lossRepository;
    @Autowired
    private LendingRepository lendingRepository;
    @Autowired
    private LendingPolicySettingRepository policySettingRepository;
    @Autowired
    private ReaderReplicaRepository readerRepository;
    @Autowired
    private BookReplicaRepository bookRepository;
    @Autowired
    private BookCopyReplicaRepository copyRepository;
    @Autowired
    private OutboxEventRepository outboxRepository;
    @Autowired
    private ProcessedEventRepository processedEventRepository;
    @Autowired
    private FeatureSwitchRepository featureRepository;
    @Autowired
    private FeatureChangeRepository featureChangeRepository;
    @Autowired
    private ExperimentRunRepository experimentRepository;
    @Autowired
    private ExposureRepository exposureRepository;
    @Autowired
    private MeterRegistry meters;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Value("${jwt.public.key}")
    private RSAPublicKey rsaPublicKey;
    @Value("classpath:rsa.private.key")
    private RSAPrivateKey rsaPrivateKey;

    @BeforeEach
    void setUp() {
        clock.set(TODAY);
        featureRepository.deleteAll();
        featureChangeRepository.deleteAll();
        experimentRepository.deleteAll();
        exposureRepository.deleteAll();
        outboxRepository.deleteAll();
        processedEventRepository.deleteAll();
        lossRepository.deleteAll();
        lendingRepository.deleteAll();
        policySettingRepository.deleteAll();
        copyRepository.deleteAll();
        bookRepository.deleteAll();
        readerRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM lending_number_sequences");

        bookEvent("BOOK_CREATED", ISBN, "O Principezinho", "Infantil", 1);
        copyEvent("BookCopyAdded", COPY_1, "AVAILABLE", 1);
        copyEvent("BookCopyAdded", COPY_2, "AVAILABLE", 1);
        readerEvent("ReaderRegistered", READER, READER_USER, "ACTIVE", false, Instant.parse("2026-12-01T10:00:00Z"));
        readerEvent("ReaderRegistered", OTHER_READER, OTHER_USER, "ACTIVE", false,
                Instant.parse("2026-12-01T10:00:00Z"));
        outboxRepository.deleteAll();
    }

    // ---------------------------------------------------------------- API

    @Test
    void healthIsPublicAndTheApiNeedsAToken() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/lendings/2026/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void aLibrarianCreatesALendingWithTheP1Representation() throws Exception {
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/lendings/2026/1"))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(header().string("Content-Type", "application/hal+json"))
                .andExpect(jsonPath("$.lendingNumber").value("2026/1"))
                .andExpect(jsonPath("$.bookTitle").value("O Principezinho"))
                .andExpect(jsonPath("$.startDate").value("2026-12-15"))
                .andExpect(jsonPath("$.limitDate").value("2026-12-30"))
                .andExpect(jsonPath("$.daysUntilReturn").value(15))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/lendings/2026/1"))
                .andExpect(jsonPath("$._links.book.href").value("http://localhost/api/books/" + ISBN))
                .andExpect(jsonPath("$._links.reader.href").value("http://localhost/api/readers/" + READER));

        OutboxEvent event = singleEvent("LendingCreated");
        assertThat(event.getRoutingKey()).isEqualTo("lendings.lending.created");
        JsonNode payload = payload(event);
        assertThat(payload.path("copyId").asText()).isEqualTo(COPY_1);
        assertThat(payload.path("readerNumber").asText()).isEqualTo(READER);
        assertThat(payload.path("genre").asText()).isEqualTo("Infantil");
        assertThat(payload.path("limitDate").asText()).isEqualTo("2026-12-30");
    }

    @Test
    void aReaderCannotCreateLendings() throws Exception {
        mockMvc.perform(post("/api/lendings").header("Authorization", reader(READER_USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anInvalidBodyIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isbn\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void twoLendingsTakeDifferentCopiesAndAThirdHasNoCopy() throws Exception {
        createLending(READER);
        createLending(OTHER_READER);

        assertThat(lendingRepository.findLentCopyIds(ISBN)).containsExactlyInAnyOrder(COPY_1, COPY_2);
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void aLostCopyIsNeverLent() throws Exception {
        copyEvent("BookCopyStatusChanged", COPY_1, "LOST", 2);

        createLending(READER);

        assertThat(lendingRepository.findLentCopyIds(ISBN)).containsExactly(COPY_2);
    }

    @Test
    void anUnknownBookOrReaderIsNotFound() throws Exception {
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"9780000000002\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"2026/99\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aBlockedReaderIsRefused() throws Exception {
        readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", true, Instant.parse("2026-12-10T10:00:00Z"));

        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.details[0]").value("Reader " + READER + " is blocked for new lendings"));
    }

    @Test
    void theStandardPolicyRefusesTheFourthLending() throws Exception {
        for (int i = 3; i <= 5; i++) {
            copyEvent("BookCopyAdded", "COPY-9782826012092-0" + i, "AVAILABLE", 1);
        }
        createLending(READER);
        createLending(READER);
        createLending(READER);

        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyTheOwnerOrALibrarianSeesALending() throws Exception {
        createLending(READER);

        mockMvc.perform(get("/api/lendings/2026/1").header("Authorization", reader(READER_USER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lendingNumber").value("2026/1"));
        mockMvc.perform(get("/api/lendings/2026/1").header("Authorization", librarian()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/lendings/2026/1").header("Authorization", reader(OTHER_USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/lendings/2026/9").header("Authorization", librarian()))
                .andExpect(status().isNotFound());
    }

    @Test
    void theOwnerReturnsTheLendingWithIfMatch() throws Exception {
        createLending(READER);
        outboxRepository.deleteAll();
        clock.set(TODAY.plusDays(17));

        mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(OTHER_USER))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(READER_USER))
                        .header("If-Match", "\"7\"").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(READER_USER))
                        .header("If-Match", "\"0\"").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentary\":\"Lovely\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""))
                .andExpect(jsonPath("$.returnedDate").value("2027-01-01"))
                .andExpect(jsonPath("$.daysOverdue").value(2))
                .andExpect(jsonPath("$.fineValueInCents").value(400));

        JsonNode payload = payload(singleEvent("LendingReturned"));
        assertThat(payload.path("copyId").asText()).isEqualTo(COPY_1);
        assertThat(payload.path("daysDelayed").asInt()).isEqualTo(2);
        assertThat(payload.path("fineValueInCents").asInt()).isEqualTo(400);

        mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(READER_USER))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aReturnedCopyCanBeLentAgain() throws Exception {
        createLending(READER);
        createLending(OTHER_READER);
        lendingService.setReturned("2026/1", null, 0);

        createLending(OTHER_READER);

        assertThat(lendingRepository.findLentCopyIds(ISBN)).containsExactlyInAnyOrder(COPY_1, COPY_2);
    }

    @Test
    void renewingExtendsTheLimitDateUntilTheMaximumOfRenewals() throws Exception {
        createLending(READER);
        outboxRepository.deleteAll();

        mockMvc.perform(post("/api/lendings/2026/1/renew").header("Authorization", reader(OTHER_USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/lendings/2026/1/renew").header("Authorization", reader(READER_USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitDate").value("2027-01-14"));
        mockMvc.perform(post("/api/lendings/2026/1/renew").header("Authorization", librarian())
                        .header("If-Match", "\"1\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitDate").value("2027-01-29"));
        mockMvc.perform(post("/api/lendings/2026/1/renew").header("Authorization", librarian()))
                .andExpect(status().isForbidden());

        assertThat(outboxRepository.findAll()).extracting(OutboxEvent::getEventType)
                .containsExactly("LendingRenewed", "LendingRenewed");
    }

    @Test
    void overdueLendingsAreListedAndNotifiedOnce() throws Exception {
        createLending(READER);
        outboxRepository.deleteAll();

        mockMvc.perform(get("/api/lendings/overdue").header("Authorization", librarian()))
                .andExpect(status().isNotFound());

        clock.set(TODAY.plusDays(18));
        mockMvc.perform(get("/api/lendings/overdue").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"number\":1,\"limit\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].lendingNumber").value("2026/1"))
                .andExpect(jsonPath("$.items[0].daysOverdue").value(3));
        mockMvc.perform(get("/api/lendings/overdue").header("Authorization", reader(READER_USER)))
                .andExpect(status().isForbidden());

        assertThat(lendingService.notifyOverdueLendings(50)).isEqualTo(1);
        assertThat(lendingService.notifyOverdueLendings(50)).isZero();
        JsonNode payload = payload(singleEvent("LendingOverdue"));
        assertThat(payload.path("daysOverdue").asInt()).isEqualTo(3);
        assertThat(payload.path("fineValueInCents").asInt()).isEqualTo(600);
    }

    @Test
    void averageDurationAndSearchAreForLibrarians() throws Exception {
        createLending(READER);
        createLending(OTHER_READER);
        clock.set(TODAY.plusDays(4));
        lendingService.setReturned("2026/1", null, 0);

        mockMvc.perform(get("/api/lendings/avgDuration").header("Authorization", librarian()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lendingsAverageDuration").value(4.0));
        mockMvc.perform(post("/api/lendings/search").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"page\":{\"number\":1,\"limit\":10},\"query\":{\"returned\":false}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].lendingNumber").value("2026/2"));
        mockMvc.perform(post("/api/lendings/search").header("Authorization", reader(READER_USER))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- replicas

    // ---------------------------------------------------------------- lending policies (administration API of P1)

    @Nested
    class LendingPolicies {

        private static final String POLICIES = "/api/admin/lending-policies";
        private static final String VIP = "{\"policyName\":\"VIP\",\"description\":\"Long loans\",\"durationInDays\":45,"
                + "\"maxSimultaneousLendings\":9,\"fineValuePerDayInCents\":100,\"priority\":50,%s}";

        @Test
        void listsThePoliciesOfTheSpecificationWithTheConfiguredValues() throws Exception {
            mockMvc.perform(get(POLICIES).header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].policyName").value("ADAPTIVE"))
                    .andExpect(jsonPath("$[1].policyName").value("STANDARD"))
                    .andExpect(jsonPath("$[1].durationInDays").value(15))
                    .andExpect(jsonPath("$[1].maxSimultaneousLendings").value(3));
        }

        @Test
        void onlyLibrariansAndAdministratorsManageThePolicies() throws Exception {
            mockMvc.perform(get(POLICIES)).andExpect(status().isUnauthorized());
            mockMvc.perform(get(POLICIES).header("Authorization", reader(READER_USER)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(POLICIES + "/VIP").header("Authorization", reader(READER_USER)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get(POLICIES).header("Authorization", "Bearer " + jwt("3,admin@mail.com", "ADMIN")))
                    .andExpect(status().isOk());
        }

        /** The maximum and the fine that are not sent stay as they were. */
        @Test
        void aChangedPolicyAppliesToTheNextLending() throws Exception {
            createLending(OTHER_READER);
            change("standard", "{\"durationInDays\":20}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.durationInDays").value(20))
                    .andExpect(jsonPath("$.maxSimultaneousLendings").value(3));

            createLending(READER);

            assertThat(lendingRepository.findByLendingNumber("2026/1").orElseThrow().getLimitDate())
                    .isEqualTo(TODAY.plusDays(15));
            assertThat(lendingRepository.findByLendingNumber("2026/2").orElseThrow().getLimitDate())
                    .isEqualTo(TODAY.plusDays(20));
        }

        @Test
        void invalidChangesAreRefusedAndChangeNothing() throws Exception {
            change("STANDARD", "{\"durationInDays\":0}").andExpect(status().isBadRequest());
            change("STANDARD", "{\"durationInDays\":10,\"maxSimultaneousLendings\":0}")
                    .andExpect(status().isBadRequest());
            // 3.5: LongPeriod >= StandardPeriod
            change("ADAPTIVE", "{\"durationInDays\":1}").andExpect(status().isBadRequest());
            change("NONE", "{\"durationInDays\":10}").andExpect(status().isNotFound());

            assertThat(policySettingRepository.count()).isZero();
        }

        @Test
        void aDynamicPolicyAppliesToTheLendingsThatMeetItsCriteria() throws Exception {
            define(String.format(VIP, "\"readerTypeKeyword\":\"READER4\",\"bookGenre\":\"infantil\""))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.description").value("Long loans"))
                    .andExpect(jsonPath("$.priority").value(50));

            createLending(READER);
            createLending(OTHER_READER);

            Lending vip = lendingRepository.findByLendingNumber("2026/1").orElseThrow();
            assertThat(vip.getPolicyName()).isEqualTo("VIP");
            assertThat(vip.getLimitDate()).isEqualTo(TODAY.plusDays(45));
            assertThat(vip.getFineValuePerDayInCents()).isEqualTo(100);
            assertThat(lendingRepository.findByLendingNumber("2026/2").orElseThrow().getPolicyName())
                    .isEqualTo("STANDARD");
        }

        @Test
        void aDynamicPolicyIsReplacedAndRemovedWhateverTheCaseOfItsName() throws Exception {
            define(String.format(VIP, "\"minActiveLendings\":1")).andExpect(status().isCreated());
            define(String.format(VIP, "\"minActiveLendings\":2").replace("\"VIP\"", "\"vip\"").replace("45", "60"))
                    .andExpect(status().isCreated());
            change("Vip", "{\"durationInDays\":61}").andExpect(status().isOk());

            mockMvc.perform(get(POLICIES + "/VIP").header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.durationInDays").value(61));
            assertThat(policySettingRepository.findAll()).singleElement()
                    .satisfies(setting -> assertThat(setting.getCriteriaMinActive()).isEqualTo(2));

            remove("vip").andExpect(status().isNoContent());
            remove("vip").andExpect(status().isNotFound());
        }

        @Test
        void thePoliciesOfTheSpecificationCannotBeReplacedOrRemoved() throws Exception {
            define(String.format(VIP, "\"minActiveLendings\":1").replace("VIP", "standard"))
                    .andExpect(status().isConflict());
            remove("ADAPTIVE").andExpect(status().isConflict());
        }

        @Test
        void aChangedPolicyOfTheSpecificationReturnsToItsSetupValues() throws Exception {
            change("STANDARD", "{\"durationInDays\":20}").andExpect(status().isOk());

            remove("standard").andExpect(status().isNoContent());

            mockMvc.perform(get(POLICIES + "/STANDARD").header("Authorization", librarian()))
                    .andExpect(jsonPath("$.durationInDays").value(15));
            remove("standard").andExpect(status().isConflict());
        }

        @Test
        void aPolicyWithoutNameIsABadRequest() throws Exception {
            define(String.format(VIP, "\"minActiveLendings\":1").replace("VIP", " "))
                    .andExpect(status().isBadRequest());
        }

        /** A change saved before the setup-time configuration became stricter: the configured policy is used. */
        @Test
        void aChangeThatIsNoLongerValidIsIgnored() throws Exception {
            LendingPolicySetting old = new LendingPolicySetting("ADAPTIVE", null, 25);
            old.changeParameters(1, 5, 200);
            policySettingRepository.save(old);

            createLending(READER);

            mockMvc.perform(get(POLICIES + "/ADAPTIVE").header("Authorization", librarian()))
                    .andExpect(jsonPath("$.durationInDays").value(30));
        }

        private ResultActions change(String name, String body) throws Exception {
            return mockMvc.perform(put(POLICIES + "/" + name).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON).content(body));
        }

        private ResultActions define(String body) throws Exception {
            return mockMvc.perform(post(POLICIES).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON).content(body));
        }

        private ResultActions remove(String name) throws Exception {
            return mockMvc.perform(delete(POLICIES + "/" + name).header("Authorization", librarian()));
        }
    }

    // ---------------------------------------------------------------- history for the statistics of lms-books

    @Nested
    class LendingHistory {

        @Autowired
        private LendingEventPublisher eventPublisher;
        @Autowired
        private PlatformTransactionManager transactionManager;

        @Test
        void isCompleteEvenWithoutLendings() {
            assertThat(history(2).publishAll()).isEqualTo(1);

            JsonNode page = payload(singleEvent("LendingHistorySnapshot"));
            assertThat(page.path("last").asBoolean()).isTrue();
            assertThat(page.path("lendings").isArray()).isTrue();
            assertThat(page.path("lendings")).isEmpty();
        }

        @Test
        void bringsEveryLendingOnceInPages() throws Exception {
            createLending(READER);
            createLending(OTHER_READER);
            Lending first = lendingRepository.findByLendingNumber("2026/1").orElseThrow();
            first.markReturned(first.getVersion(), null, TODAY.plusDays(4));
            lendingRepository.save(first);
            createLending(READER);
            outboxRepository.deleteAll();

            assertThat(history(2).publishAll()).isEqualTo(2);

            List<JsonNode> pages = outboxRepository.findAll().stream()
                    .sorted(Comparator.comparing(OutboxEvent::getAggregateId))
                    .map(LMSLendingsIntegrationIT.this::payload).toList();
            assertThat(pages).extracting(page -> page.path("last").asBoolean()).containsExactly(false, true);
            assertThat(pages.get(0).findValuesAsText("lendingNumber")).containsExactly("2026/1", "2026/2");
            assertThat(pages.get(1).findValuesAsText("lendingNumber")).containsExactly("2026/3");
            assertThat(pages.get(0).at("/lendings/0/returnedDate").asText()).isEqualTo("2026-12-19");
            assertThat(pages.get(0).at("/lendings/0/startDate").asText()).isEqualTo("2026-12-15");
            assertThat(pages.get(0).at("/lendings/1/returnedDate").isNull()).isTrue();
        }

        /** A last page that is exactly full is not followed by an empty one. */
        @Test
        void aFullPageCanBeTheLastOne() throws Exception {
            createLending(READER);
            createLending(OTHER_READER);
            outboxRepository.deleteAll();

            assertThat(history(2).publishAll()).isEqualTo(1);
            assertThat(payload(singleEvent("LendingHistorySnapshot")).path("last").asBoolean()).isTrue();
        }

        private LendingHistoryService history(int pageSize) {
            return new LendingHistoryService(lendingRepository, eventPublisher, transactionManager, pageSize);
        }
    }

    @Nested
    class Replicas {

        @Test
        void anOlderBookVersionIsIgnored() {
            bookEvent("BOOK_UPDATED", ISBN, "Le Petit Prince", "Infantil", 3);
            bookEvent("BOOK_UPDATED", ISBN, "Old title", "Infantil", 2);

            assertThat(bookRepository.findById(ISBN).orElseThrow().getTitle()).isEqualTo("Le Petit Prince");
        }

        @Test
        void aSnapshotOnlyFillsInTheMissingReaders() {
            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", true, Instant.EPOCH);
            readerEvent("ReaderUpdated", "2025/9", "old@mail.com", "ACTIVE", false, Instant.EPOCH);

            assertThat(readerRepository.findById(READER).orElseThrow().isBlockedForLending()).isFalse();
            assertThat(readerRepository.findById("2025/9").orElseThrow().getMembershipStatus()).isEqualTo("ACTIVE");
        }

        @Test
        void anOlderReaderEventIsIgnored() {
            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", true, Instant.parse("2026-12-10T10:00:00Z"));
            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", false, Instant.parse("2026-12-05T10:00:00Z"));

            assertThat(readerRepository.findById(READER).orElseThrow().isBlockedForLending()).isTrue();
        }

        @Test
        void aRedeliveredEventIsProcessedOnce() {
            String raw = bookJson(UUID.randomUUID(), "BOOK_UPDATED", ISBN, "Le Petit Prince", "Infantil", 5);

            assertThat(replicaConsumer.handleCatalogEvent(parse(raw))).isTrue();
            assertThat(replicaConsumer.handleCatalogEvent(parse(raw))).isFalse();
        }

        @Test
        void anOlderCopyStateHandledAtTheSameTimeByAnotherReplicaDoesNotWin() throws Exception {
            whileAnotherReplicaApplies(() -> copyEvent("BookCopyStatusChanged", COPY_1, "LOST", 3),
                    () -> copyEvent("BookCopyStatusChanged", COPY_1, "LENT", 2));

            assertThat(copyRepository.findById(COPY_1).orElseThrow().isLost()).isTrue();
        }

        @Test
        void anOlderBookStateHandledAtTheSameTimeByAnotherReplicaDoesNotWin() throws Exception {
            whileAnotherReplicaApplies(() -> bookEvent("BOOK_UPDATED", ISBN, "Le Petit Prince", "Infantil", 3),
                    () -> bookEvent("BOOK_UPDATED", ISBN, "Old title", "Infantil", 2));

            assertThat(bookRepository.findById(ISBN).orElseThrow().getTitle()).isEqualTo("Le Petit Prince");
        }

        /** The newer event is applied but not committed yet when the older one starts, as with two replicas. */
        private void whileAnotherReplicaApplies(Runnable newer, Runnable older) throws Exception {
            CompletableFuture<Void> late = new TransactionTemplate(consumerTransactions).execute(tx -> {
                newer.run();
                copyRepository.flush();
                CompletableFuture<Void> started = CompletableFuture.runAsync(older);
                // Without the row lock it reads the old version here and overwrites the newer one after the commit.
                assertThat(started).failsWithin(Duration.ofMillis(500)).withThrowableOfType(TimeoutException.class);
                return started;
            });
            late.get(10, TimeUnit.SECONDS);
        }
    }

    // ---------------------------------------------------------------- RF2 Saga

    @Nested
    class CloseMembershipSaga {

        private final UUID sagaId = UUID.fromString("4a2f2f3e-1d55-4d7c-9a51-2b3c4d5e6f70");

        @Test
        void aReaderWithActiveLoansCannotBeClosed() throws Exception {
            createLending(READER);
            outboxRepository.deleteAll();

            sagaEvent("ReaderClosureRequested", READER);

            OutboxEvent answer = singleEvent("ReaderHasActiveLoans");
            assertThat(answer.getRoutingKey()).isEqualTo("lendings.reader.has.active.loans");
            assertThat(answer.getCorrelationId()).isEqualTo(sagaId);
            assertThat(payload(answer).path("activeLoansCount").asInt()).isEqualTo(1);
        }

        @Test
        void aVerifiedReaderCannotBorrowUntilTheSagaIsCancelled() throws Exception {
            sagaEvent("ReaderClosureRequested", READER);

            OutboxEvent answer = singleEvent("ReaderLoansVerified");
            assertThat(answer.getRoutingKey()).isEqualTo("lendings.reader.loans.verified");
            assertThat(payload(answer).path("username").asText()).isEqualTo(READER_USER);
            assertThat(payload(answer).path("sagaId").asText()).isEqualTo(sagaId.toString());

            mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                    .andExpect(status().isForbidden());

            sagaEvent("ReaderClosureCancelled", READER);
            createLending(READER);
        }

        @Test
        void aClosedMembershipCannotBorrow() throws Exception {
            sagaEvent("ReaderClosureRequested", READER);
            sagaEvent("ReaderMembershipClosed", READER);

            assertThat(readerRepository.findById(READER).orElseThrow().getMembershipStatus()).isEqualTo("CLOSED");
            mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void theLendingHistoryIsKeptAfterTheMembershipIsClosed() throws Exception {
            createLending(READER);
            lendingService.setReturned("2026/1", null, 0);
            outboxRepository.deleteAll();

            sagaEvent("ReaderClosureRequested", READER);
            singleEvent("ReaderLoansVerified");
            sagaEvent("ReaderMembershipClosed", READER);

            assertThat(readerRepository.findById(READER).orElseThrow().getMembershipStatus()).isEqualTo("CLOSED");
            mockMvc.perform(get("/api/lendings/2026/1").header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lendingNumber").value("2026/1"))
                    .andExpect(jsonPath("$.returnedDate").isNotEmpty())
                    .andExpect(jsonPath("$._links.reader.href").value("http://localhost/api/readers/" + READER));
        }

        @Test
        void aReaderEventArrivingAfterTheClosureDoesNotReopenTheMembership() {
            sagaEvent("ReaderClosureRequested", READER);
            sagaEvent("ReaderMembershipClosed", READER);

            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", false, Instant.parse("2026-12-15T09:59:59Z"));

            assertThat(readerRepository.findById(READER).orElseThrow().getMembershipStatus()).isEqualTo("CLOSED");
        }

        @Test
        void aSecondSagaForTheSameReaderIsRefused() {
            sagaEvent("ReaderClosureRequested", READER);
            outboxRepository.deleteAll();

            sagaConsumer.handleSagaEvent(parse(sagaJson(UUID.randomUUID(), UUID.randomUUID(),
                    "ReaderClosureRequested", READER)));

            assertThat(payload(singleEvent("ReaderHasActiveLoans")).path("reason").asText())
                    .contains("already being closed");
        }

        @Test
        void aReaderNotYetReplicatedIsVerifiedAndHeld() {
            sagaEvent("ReaderClosureRequested", "2026/77");

            singleEvent("ReaderLoansVerified");
            assertThat(readerRepository.findById("2026/77").orElseThrow().getClosureSagaId()).isEqualTo(sagaId);
        }

        @Test
        void aRequestWithoutReaderIsAnsweredWithAFailure() {
            sagaEvent("ReaderClosureRequested", "");

            assertThat(payload(singleEvent("ReaderHasActiveLoans")).path("reason").asText())
                    .contains("readerNumber");
        }

        private void sagaEvent(String eventType, String readerNumber) {
            sagaConsumer.handleSagaEvent(parse(sagaJson(UUID.randomUUID(), sagaId, eventType, readerNumber)));
        }

        private String sagaJson(UUID eventId, UUID saga, String eventType, String readerNumber) {
            return String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"occurredAt\":\"2026-12-15T10:00:00Z\","
                    + "\"correlationId\":\"%s\",\"payload\":{\"sagaId\":\"%s\",\"readerNumber\":\"%s\","
                    + "\"username\":\"%s\"}}", eventId, eventType, saga, saga, readerNumber, READER_USER);
        }
    }

    // ---------------------------------------------------------------- RF3 Saga

    @Nested
    class LostCopySaga {

        private static final String REPLY_AT = "2026-12-15T12:00:01Z";

        @Test
        void oneRequestStartsTheSagaAndTheLendingWaits() throws Exception {
            UUID sagaId = reportLoss();

            JsonNode request = payload(singleEvent("BookCopyLossReported"));
            OutboxEvent event = singleEvent("BookCopyLossReported");
            assertThat(event.getRoutingKey()).isEqualTo("lendings.bookcopy.loss.reported");
            assertThat(event.getCorrelationId()).isEqualTo(sagaId);
            assertThat(request.path("sagaId").asText()).isEqualTo(sagaId.toString());
            assertThat(request.path("lendingNumber").asText()).isEqualTo("2026/1");
            assertThat(request.path("copyId").asText()).isEqualTo(COPY_1);
            assertThat(request.path("readerNumber").asText()).isEqualTo(READER);
            assertThat(lending().isActive()).isTrue();

            mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(READER_USER))
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isConflict());
            mockMvc.perform(post("/api/lendings/2026/1/renew").header("Authorization", librarian()))
                    .andExpect(status().isConflict());
            mockMvc.perform(post("/api/lendings/2026/1/loss").header("Authorization", librarian()))
                    .andExpect(status().isConflict());
            refusesNewLending();
            singleEvent("BookCopyLossReported");
        }

        @Test
        void bothConfirmationsCloseTheLendingAndKeepTheHistory() throws Exception {
            UUID sagaId = reportLoss();

            copyMarkedLost(sagaId);
            sagaStatus(sagaId, "PENDING").andExpect(jsonPath("$.copyMarkedLost").value(true))
                    .andExpect(jsonPath("$.readerBlocked").value(false));
            assertThat(lending().isActive()).isTrue();

            readerBlocked(sagaId);

            sagaStatus(sagaId, "COMPLETED")
                    .andExpect(jsonPath("$.lendingNumber").value("2026/1"))
                    .andExpect(jsonPath("$.readerNumber").value(READER))
                    .andExpect(jsonPath("$.isbn").value(ISBN))
                    .andExpect(jsonPath("$.copyId").value(COPY_1));
            mockMvc.perform(get("/api/lendings/2026/1").header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.bookTitle").value("O Principezinho"))
                    .andExpect(jsonPath("$.lostDate").value("2026-12-15"))
                    .andExpect(jsonPath("$._links.reader.href").value("http://localhost/api/readers/" + READER))
                    .andExpect(jsonPath("$._links.book.href").value("http://localhost/api/books/" + ISBN));
            assertThat(lending().getOutcome()).isEqualTo(LendingOutcome.LOST);
            assertThat(copyRepository.findById(COPY_1).orElseThrow().isLost()).isTrue();
            singleEvent("BookCopyLossReported");

            // The reader is blocked and the lost copy is not offered to anyone else.
            refusesNewLending();
            createLending(OTHER_READER);
            assertThat(lendingRepository.findLentCopyIds(ISBN)).containsExactly(COPY_2);
        }

        @Test
        void theOrderOfTheConfirmationsDoesNotMatter() throws Exception {
            UUID sagaId = reportLoss();

            readerBlocked(sagaId);
            assertThat(lending().isActive()).isTrue();
            copyMarkedLost(sagaId);

            assertThat(lending().getOutcome()).isEqualTo(LendingOutcome.LOST);
        }

        @Test
        void anOlderReaderEventDoesNotUndoTheBlock() throws Exception {
            UUID sagaId = reportLoss();
            copyMarkedLost(sagaId);
            readerBlocked(sagaId);

            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", false,
                    Instant.parse("2026-12-15T11:59:00Z"));

            assertThat(readerRepository.findById(READER).orElseThrow().isBlockedForLending()).isTrue();
        }

        @Test
        void aFailureAfterAConfirmationIsCompensated() throws Exception {
            UUID sagaId = reportLoss();
            copyMarkedLost(sagaId);
            outboxRepository.deleteAll();

            reply(sagaId, "ReaderBlockFailed", "\"errorReason\":\"Reader not found: 2026/4\"");

            OutboxEvent event = singleEvent("BookCopyLossCancelled");
            assertThat(event.getRoutingKey()).isEqualTo("lendings.bookcopy.loss.cancelled");
            assertThat(payload(event).path("copyId").asText()).isEqualTo(COPY_1);
            assertThat(payload(event).path("reason").asText()).isEqualTo("PARTICIPANT_FAILURE");
            sagaStatus(sagaId, "FAILED")
                    .andExpect(jsonPath("$.failureReason").value("lms-readers: Reader not found: 2026/4"));

            // The lending goes on: once lms-books restores the copy it can be returned, and the reader can borrow.
            copyEvent("BookCopyStatusChanged", COPY_1, "LENT", 3);
            assertThat(copyRepository.findById(COPY_1).orElseThrow().isLost()).isFalse();
            createLending(READER);
            mockMvc.perform(patch("/api/lendings/2026/1").header("Authorization", reader(READER_USER))
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isOk());
        }

        @Test
        void aConfirmationAfterTheFailureIsCompensatedAgain() throws Exception {
            UUID sagaId = reportLoss();
            reply(sagaId, "BookCopyMarkLostFailed", "\"errorReason\":\"COPY_ALREADY_LOST\"");
            outboxRepository.deleteAll();

            readerBlocked(sagaId);

            assertThat(payload(singleEvent("BookCopyLossCancelled")).path("reason").asText())
                    .isEqualTo("LATE_CONFIRMATION");
            assertThat(lending().isLossPending()).isFalse();
            assertThat(readerRepository.findById(READER).orElseThrow().isBlockedForLending()).isFalse();
        }

        @Test
        void aSecondFailureIsIgnored() throws Exception {
            UUID sagaId = reportLoss();
            reply(sagaId, "BookCopyMarkLostFailed", "\"errorReason\":\"COPY_NOT_FOUND\"");
            outboxRepository.deleteAll();

            reply(sagaId, "ReaderBlockFailed", "\"errorReason\":\"Reader not found\"");

            assertThat(outboxRepository.findAll()).isEmpty();
            sagaStatus(sagaId, "FAILED")
                    .andExpect(jsonPath("$.failureReason").value("lms-books: COPY_NOT_FOUND"));
        }

        @Test
        void withoutAllTheRepliesTheSagaIsCancelledOnlyAfterTheDeadline() throws Exception {
            UUID sagaId = reportLoss();
            copyMarkedLost(sagaId);
            outboxRepository.deleteAll();
            Instant deadline = lossRepository.findById(sagaId).orElseThrow().getDeadline();

            assertThat(lossService.cancelOverdue(deadline)).isZero();
            assertThat(lossService.cancelOverdue(deadline.plusMillis(1))).isEqualTo(1);
            assertThat(lossService.cancelOverdue(deadline.plusSeconds(60))).isZero();

            assertThat(payload(singleEvent("BookCopyLossCancelled")).path("reason").asText())
                    .isEqualTo("SAGA_TIMEOUT");
            sagaStatus(sagaId, "CANCELLED").andExpect(jsonPath("$.failureReason").value("SAGA_TIMEOUT"));
            assertThat(lending().isActive()).isTrue();
            assertThat(lending().isLossPending()).isFalse();

            // The loss can be reported again, in a new Saga.
            outboxRepository.deleteAll();
            mockMvc.perform(post("/api/lendings/2026/1/loss").header("Authorization", librarian()))
                    .andExpect(status().isAccepted());
        }

        @Test
        void aRedeliveredReplyHasNoSecondEffect() throws Exception {
            UUID sagaId = reportLoss();
            String raw = replyJson(UUID.randomUUID(), sagaId, "BookCopyMarkLostFailed",
                    "\"errorReason\":\"COPY_NOT_FOUND\"");
            outboxRepository.deleteAll();

            assertThat(sagaConsumer.handleSagaEvent(parse(raw))).isTrue();
            assertThat(sagaConsumer.handleSagaEvent(parse(raw))).isFalse();

            singleEvent("BookCopyLossCancelled");
        }

        @Test
        void repliesOfUnknownOrCompletedSagasChangeNothing() throws Exception {
            readerBlocked(UUID.randomUUID());
            UUID sagaId = reportLoss();
            copyMarkedLost(sagaId);
            readerBlocked(sagaId);
            outboxRepository.deleteAll();

            readerBlocked(sagaId);
            reply(sagaId, "ReaderBlockFailed", "\"errorReason\":\"late\"");

            assertThat(outboxRepository.findAll()).isEmpty();
            sagaStatus(sagaId, "COMPLETED");
        }

        @Test
        void onlyALibrarianReportsAndFollowsALoss() throws Exception {
            createLending(READER);

            mockMvc.perform(post("/api/lendings/2026/1/loss")).andExpect(status().isUnauthorized());
            mockMvc.perform(post("/api/lendings/2026/1/loss").header("Authorization", reader(READER_USER)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/lendings/losses/" + UUID.randomUUID())
                            .header("Authorization", reader(READER_USER)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/lendings/losses/" + UUID.randomUUID()).header("Authorization", librarian()))
                    .andExpect(status().isNotFound());
        }

        @Test
        void anUnknownOrEndedLendingIsRefused() throws Exception {
            mockMvc.perform(post("/api/lendings/2026/9/loss").header("Authorization", librarian()))
                    .andExpect(status().isNotFound());
            createLending(READER);
            lendingService.setReturned("2026/1", null, 0);
            outboxRepository.deleteAll();

            mockMvc.perform(post("/api/lendings/2026/1/loss").header("Authorization", librarian()))
                    .andExpect(status().isConflict());

            assertThat(outboxRepository.findAll()).isEmpty();
            assertThat(lossRepository.findAll()).isEmpty();
        }

        /** Lends COPY_1 to READER and reports it lost; the outbox keeps only the Saga request. */
        private UUID reportLoss() throws Exception {
            createLending(READER);
            outboxRepository.deleteAll();
            MvcResult result = mockMvc.perform(post("/api/lendings/2026/1/loss").header("Authorization", librarian()))
                    .andExpect(status().isAccepted())
                    .andExpect(header().string("Retry-After", "2"))
                    .andExpect(jsonPath("$.status").value("PENDING"))
                    .andReturn();
            String sagaId = objectMapper.readTree(body(result)).path("sagaId").asText();
            assertThat(result.getResponse().getHeader("Location"))
                    .isEqualTo("http://localhost/api/lendings/losses/" + sagaId);
            return UUID.fromString(sagaId);
        }

        private Lending lending() {
            return lendingRepository.findByLendingNumber("2026/1").orElseThrow();
        }

        private void refusesNewLending() throws Exception {
            mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + READER + "\"}"))
                    .andExpect(status().isForbidden());
        }

        private ResultActions sagaStatus(UUID sagaId, String expected) throws Exception {
            return mockMvc.perform(get("/api/lendings/losses/" + sagaId).header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(expected));
        }

        private void copyMarkedLost(UUID sagaId) {
            reply(sagaId, "BookCopyMarkedLost", String.format(
                    "\"isbn\":\"%s\",\"copyId\":\"%s\",\"status\":\"LOST\",\"version\":2", ISBN, COPY_1));
        }

        private void readerBlocked(UUID sagaId) {
            reply(sagaId, "ReaderBlocked", "\"readerNumber\":\"" + READER + "\",\"blocked\":true");
        }

        private void reply(UUID sagaId, String eventType, String fields) {
            sagaConsumer.onSagaMessage(replyJson(UUID.randomUUID(), sagaId, eventType, fields));
        }

        private String replyJson(UUID eventId, UUID sagaId, String eventType, String fields) {
            return String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"occurredAt\":\"%s\","
                    + "\"payload\":{\"sagaId\":\"%s\",%s}}", eventId, eventType, REPLY_AT, sagaId, fields);
        }
    }

    // ---------------------------------------------------------------- dark launch and kill switch (#50)

    @Nested
    class LendingEligibilityFeature {

        private static final String FEATURE = "/api/lendings/features/lending-eligibility";

        @Test
        void aDarkFeatureLooksLikeARouteThatDoesNotExist() throws Exception {
            String unknown = body(mockMvc.perform(get("/api/lendings/nothing").header("Authorization", librarian()))
                    .andExpect(status().isNotFound()).andReturn());

            for (String token : List.of(librarian(), reader(READER_USER))) {
                String hidden = body(mockMvc.perform(get("/api/lendings/eligibility").header("Authorization", token))
                        .andExpect(status().isNotFound()).andReturn());
                assertThat(hidden).isEqualTo(unknown.replace("nothing", "eligibility"));
            }
            // The header alone is not enough: a reader does not become staff with it
            mockMvc.perform(check(reader(READER_USER), READER).header("X-LMS-Preview", "lending-eligibility"))
                    .andExpect(status().isNotFound());
            mockMvc.perform(check(librarian(), READER).header("X-LMS-Preview", "other")).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/lendings/eligibility")).andExpect(status().isUnauthorized());
        }

        @Test
        void theStaffPreviewsTheDarkFeature() throws Exception {
            preview(READER).andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(jsonPath("$.eligible").value(true))
                    .andExpect(jsonPath("$.policy").value("STANDARD"))
                    .andExpect(jsonPath("$.limitDate").value("2026-12-30"))
                    .andExpect(jsonPath("$.activeLendings").value(0));
            preview("2026/999").andExpect(status().isNotFound());
            preview(" ").andExpect(status().isBadRequest());

            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", true, Instant.parse("2026-12-02T10:00:00Z"));
            preview(READER).andExpect(jsonPath("$.eligible").value(false))
                    .andExpect(jsonPath("$.refusal").value("Reader 2026/4 is blocked for new lendings"))
                    .andExpect(jsonPath("$.limitDate").doesNotExist());
        }

        /** The policies in force, as in the real lending, and not the ones of the configuration. */
        @Test
        void theAnswerFollowsThePoliciesInForce() throws Exception {
            mockMvc.perform(put(LendingPolicies.POLICIES + "/STANDARD").header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"durationInDays\":20}")).andExpect(status().isOk());
            preview(READER).andExpect(jsonPath("$.limitDate").value(TODAY.plusDays(20).toString()));

            mockMvc.perform(post(LendingPolicies.POLICIES).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(String.format(LendingPolicies.VIP, "\"bookGenre\":\"infantil\""))).andExpect(status().isCreated());
            // It depends on the genre: without a book, it does not apply
            preview(READER).andExpect(jsonPath("$.policy").value("STANDARD"));
            preview(READER, ISBN).andExpect(jsonPath("$.policy").value("VIP"))
                    .andExpect(jsonPath("$.limitDate").value(TODAY.plusDays(45).toString()));
            preview(READER, "9789720706386").andExpect(status().isNotFound());

            double matches = comparisons("match");
            double mismatches = comparisons("mismatch");
            createLending(READER);
            awaitMatches(matches + 1);
            assertThat(comparisons("mismatch")).isEqualTo(mismatches);
        }

        @Test
        void aPublicFeatureShowsEachReaderHisOwnAnswer() throws Exception {
            change("{\"exposure\":\"PUBLIC\",\"reason\":\"release\"}").andExpect(status().isOk());
            mockMvc.perform(check(librarian(), READER)).andExpect(status().isOk());
            mockMvc.perform(check(reader(READER_USER), READER)).andExpect(status().isOk());
            mockMvc.perform(check(reader(READER_USER), OTHER_READER)).andExpect(status().isForbidden());
        }

        @Test
        void theKillSwitchHidesItFromEveryoneAndTurningItOnKeepsTheExposure() throws Exception {
            change("{\"enabled\":false,\"reason\":\"wrong dates\"}").andExpect(status().isOk())
                    .andExpect(header().string("ETag", "\"1\""))
                    .andExpect(jsonPath("$.exposure").value("DARK"));
            preview(READER).andExpect(status().isNotFound());
            createLending(READER); // the rest of the service does not notice

            change("{\"enabled\":true,\"reason\":\"fixed\"}").andExpect(status().isOk());
            preview(READER).andExpect(status().isOk());
            mockMvc.perform(check(librarian(), READER)).andExpect(status().isNotFound());

            mockMvc.perform(get(FEATURE + "/history").header("Authorization", librarian()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].enabled").value(false))
                    .andExpect(jsonPath("$[0].changedBy").value("maria@gmail.com"))
                    .andExpect(jsonPath("$[0].reason").value("wrong dates"))
                    .andExpect(jsonPath("$[1].revision").value(2));
        }

        @Test
        void onlyTheStaffChangesAFeatureAndSaysWhy() throws Exception {
            mockMvc.perform(get(FEATURE).header("Authorization", reader(READER_USER))).andExpect(status().isForbidden());
            mockMvc.perform(patch(FEATURE).header("Authorization", reader(READER_USER))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"exposure\":\"PUBLIC\",\"reason\":\"x\"}"))
                    .andExpect(status().isForbidden());
            change("{\"enabled\":false}").andExpect(status().isBadRequest());
            change("{\"reason\":\"nothing to change\"}").andExpect(status().isBadRequest());
            mockMvc.perform(get("/api/lendings/features/other").header("Authorization", librarian()))
                    .andExpect(status().isNotFound());
            mockMvc.perform(get(FEATURE).header("Authorization", librarian()))
                    .andExpect(jsonPath("$.revision").value(0)).andExpect(jsonPath("$.exposure").value("DARK"));
        }

        @Test
        void aChangeOverAnotherRevisionIsRefused() throws Exception {
            change("{\"enabled\":false,\"reason\":\"kill\"}").andExpect(status().isOk());
            mockMvc.perform(patch(FEATURE).header("Authorization", librarian()).header("If-Match", "\"0\"")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,\"reason\":\"on\"}"))
                    .andExpect(status().isConflict());
            mockMvc.perform(get(FEATURE).header("Authorization", librarian()))
                    .andExpect(jsonPath("$.enabled").value(false));
        }

        @Test
        void theShadowAgreesWithTheRealLendingsAndStopsWithTheKillSwitch() throws Exception {
            double matches = comparisons("match");
            double mismatches = comparisons("mismatch");
            createLending(READER);
            createLending(READER);
            awaitMatches(matches + 2);
            readerEvent("ReaderUpdated", READER, READER_USER, "ACTIVE", true, Instant.parse("2026-12-02T10:00:00Z"));
            refuse(READER);
            awaitMatches(matches + 3);

            change("{\"enabled\":false,\"reason\":\"kill\"}").andExpect(status().isOk());
            refuse(READER);
            change("{\"enabled\":true,\"reason\":\"on\"}").andExpect(status().isOk());
            refuse(READER);
            awaitMatches(matches + 4); // the queue is in order: the one in the middle did not count
            assertThat(comparisons("mismatch")).isEqualTo(mismatches);
        }

        private void refuse(String readerNumber) throws Exception {
            mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + readerNumber + "\"}"))
                    .andExpect(status().isForbidden());
        }

        private void awaitMatches(double expected) throws InterruptedException {
            for (int i = 0; i < 100 && comparisons("match") < expected; i++) {
                Thread.sleep(50);
            }
            assertThat(comparisons("match")).isEqualTo(expected);
        }

        private double comparisons(String outcome) {
            return meters.get("feature_shadow_comparisons").tag("outcome", outcome).counter().count();
        }

        private ResultActions preview(String readerNumber) throws Exception {
            return mockMvc.perform(check(librarian(), readerNumber).header("X-LMS-Preview", "lending-eligibility"));
        }

        private ResultActions preview(String readerNumber, String isbn) throws Exception {
            return mockMvc.perform(check(librarian(), readerNumber).param("isbn", isbn)
                    .header("X-LMS-Preview", "lending-eligibility"));
        }

        private MockHttpServletRequestBuilder check(String token, String readerNumber) {
            return get("/api/lendings/eligibility").param("readerNumber", readerNumber).header("Authorization", token);
        }

        private ResultActions change(String json) throws Exception {
            return mockMvc.perform(patch(FEATURE).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON).content(json));
        }
    }

    /**
     * GET /api/lendings/recommendations and its A/B experiment (ISSUE-24 / #53). In run 1, READER and OTHER_READER are
     * in the group A (samples 25 and 8) and READER_B in the group B (sample 43): see BucketTest.
     */
    @Nested
    class RecommendationsExperiment {

        private static final String RUNS = "/api/lendings/experiments/lending-recommendations/runs";
        private static final String READER_B = "2026/9";
        private static final String USER_B = "reader9@mail.com";
        private static final String POPULAR = "9782826012001";
        private static final String POPULAR_2 = "9782826012002";
        private static final String POPULAR_3 = "9782826012003";
        private static final String CHILDREN = "9782826012004";

        /** ISBN is "Infantil"; the others are more popular, except the only one left of that genre. */
        @BeforeEach
        void books() throws Exception {
            readerEvent("ReaderRegistered", READER_B, USER_B, "ACTIVE", false, Instant.parse("2026-12-01T10:00:00Z"));
            book(POPULAR, "Thriller");
            book(POPULAR_2, "Thriller");
            book(POPULAR_3, "Fantasia");
            book(CHILDREN, "Infantil");
            readerEvent("ReaderRegistered", "2026/100", "x@mail.com", "ACTIVE", false,
                    Instant.parse("2026-12-01T10:00:00Z"));
            for (String isbn : List.of(POPULAR, POPULAR_2, POPULAR_3)) {
                borrow("2026/100", isbn);
            }
        }

        @Test
        void beforeTheExperimentEveryoneGetsTheControl() throws Exception {
            borrow(READER_B, ISBN);
            recommended(USER_B, POPULAR, POPULAR_2, POPULAR_3);
            assertThat(exposureRepository.count()).isZero();
        }

        @Test
        void eachGroupGetsItsVariantAndKeepsIt() throws Exception {
            borrow(READER, ISBN);
            borrow(READER_B, ISBN);
            start(100, false).andExpect(status().isCreated()).andExpect(jsonPath("$.run").value(1))
                    .andExpect(jsonPath("$.running").value(true));
            for (int i = 0; i < 3; i++) {
                recommended(READER_USER, POPULAR, POPULAR_2, POPULAR_3);
                recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            }
            results(1).andExpect(jsonPath("$.variants[0].variant").value("A"))
                    .andExpect(jsonPath("$.variants[0].readers").value(1))
                    .andExpect(jsonPath("$.variants[0].views").value(3))
                    .andExpect(jsonPath("$.variants[1].readers").value(1))
                    .andExpect(jsonPath("$.variants[1].views").value(3))
                    .andExpect(jsonPath("$.variants[1].conversions").value(0));
        }

        @Test
        void theAnswerDoesNotTellTheVariant() throws Exception {
            borrow(READER_B, ISBN);
            start(100, false);
            mockMvc.perform(get("/api/lendings/recommendations").header("Authorization", reader(USER_B)))
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$.items[0].length()").value(3))
                    .andExpect(jsonPath("$.items[0].title").value("Livro " + CHILDREN))
                    .andExpect(jsonPath("$.items[0].genre").value("Infantil"));
        }

        @Test
        void whoIsExcludedGetsTheControlAndIsNotCounted() throws Exception {
            start(30, false);
            // no history
            recommended(READER_USER, POPULAR, POPULAR_2, POPULAR_3);
            // outside the 30 %
            borrow(READER_B, ISBN);
            recommended(USER_B, POPULAR, POPULAR_2, POPULAR_3);
            // cannot borrow
            borrow(OTHER_READER, ISBN);
            readerEvent("ReaderUpdated", OTHER_READER, OTHER_USER, "ACTIVE", true, Instant.parse("2026-12-02T10:00:00Z"));
            recommended(OTHER_USER, POPULAR, POPULAR_2, POPULAR_3);
            // staff, and a user whose reader did not reach this service yet
            mockMvc.perform(get("/api/lendings/recommendations").header("Authorization", librarian()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].isbn").value(POPULAR));
            recommended("unknown@mail.com", POPULAR, POPULAR_2, POPULAR_3);
            assertThat(exposureRepository.count()).isZero();
            for (String reason : List.of("no_history", "not_sampled", "cannot_borrow", "not_a_reader")) {
                assertThat(meters.get("experiment_requests").tag("group", "none").tag("reason", reason).counter()
                        .count()).isPositive();
            }
        }

        @Test
        void whoIsAlreadyInStaysInEvenIfItCouldNoLongerEnter() throws Exception {
            borrow(READER_B, ISBN);
            start(100, false);
            recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            readerEvent("ReaderUpdated", READER_B, USER_B, "ACTIVE", true, Instant.parse("2026-12-02T10:00:00Z"));
            recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            assertThat(exposure(READER_B).getViews()).isEqualTo(2);
        }

        @Test
        void onlyTheFirstLendingOfARecommendedBookIsAConversion() throws Exception {
            borrow(READER_B, ISBN);
            start(100, false);
            borrow(READER_B, POPULAR_3); // before the first view: does not count
            recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            borrow(READER_B, CHILDREN);
            Exposure converted = exposure(READER_B);
            assertThat(converted.getConvertedItem()).isEqualTo(CHILDREN);
            assertThat(converted.getLendings()).isEqualTo(1);
            assertThat(converted.getReaderNumber()).isEqualTo(READER_B);
            results(1).andExpect(jsonPath("$.variants[1].conversions").value(1))
                    .andExpect(jsonPath("$.variants[1].borrowers").value(1))
                    .andExpect(jsonPath("$.variants[1].lendings").value(1))
                    .andExpect(jsonPath("$.variants[0].conversions").value(0));
        }

        @Test
        void aLendingOfAnotherBookOrTooLateIsNotAConversion() throws Exception {
            borrow(READER_B, ISBN);
            borrow(READER, ISBN);
            start(100, false);
            recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            recommended(READER_USER, POPULAR, POPULAR_2, POPULAR_3);
            borrow(READER_B, POPULAR_3);
            clock.set(TODAY.plusDays(8));
            borrow(READER, POPULAR);
            assertThat(exposureRepository.findAll()).hasSize(2)
                    .allMatch(e -> e.getConvertedAt() == null && e.getLendings() == 1);
        }

        @Test
        void inAnAaTestBothGroupsGetTheControlAndAreCounted() throws Exception {
            borrow(READER_B, ISBN);
            start(100, true).andExpect(jsonPath("$.aaTest").value(true));
            recommended(USER_B, POPULAR, POPULAR_2, POPULAR_3);
            results(1).andExpect(jsonPath("$.variants[1].readers").value(1));
        }

        @Test
        void theDecisionAppliesToEveryoneAtOnceAndNothingElseIsCounted() throws Exception {
            borrow(READER, ISBN);
            borrow(READER_B, ISBN);
            start(100, false);
            recommended(USER_B, CHILDREN, POPULAR, POPULAR_2);
            decide(1, "A", "stopped to analyse").andExpect(status().isOk())
                    .andExpect(jsonPath("$.running").value(false));
            recommended(USER_B, POPULAR, POPULAR_2, POPULAR_3);
            borrow(READER_B, POPULAR);
            assertThat(exposure(READER_B).getViews()).isEqualTo(1);
            assertThat(exposure(READER_B).getLendings()).isZero();

            decide(1, "B", "B is better").andExpect(jsonPath("$.decision").value("B"))
                    .andExpect(jsonPath("$.decidedBy").exists());
            // POPULAR has no copy left
            recommended(READER_USER, CHILDREN, POPULAR_2, POPULAR_3);

            start(100, false).andExpect(jsonPath("$.run").value(2)).andExpect(jsonPath("$.baseline").value("B"));
            mockMvc.perform(get(RUNS).header("Authorization", librarian())).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].run").value(2));
            decide(1, "A", "too late").andExpect(status().isConflict());
        }

        @Test
        void refusesInvalidChanges() throws Exception {
            start(0, false).andExpect(status().isBadRequest());
            start(101, false).andExpect(status().isBadRequest());
            decide(1, "A", "nothing to decide").andExpect(status().isNotFound());
            start(50, false).andExpect(status().isCreated());
            start(50, false).andExpect(status().isConflict());
            decide(1, "A", "").andExpect(status().isBadRequest());
            mockMvc.perform(get(RUNS.replace("recommendations", "other")).header("Authorization", librarian()))
                    .andExpect(status().isNotFound());
        }

        @Test
        void onlyTheStaffControlsAndMeasures() throws Exception {
            mockMvc.perform(get(RUNS).header("Authorization", reader(READER_USER))).andExpect(status().isForbidden());
            mockMvc.perform(get(RUNS + "/1/results").header("Authorization", reader(READER_USER)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post(RUNS).header("Authorization", reader(READER_USER))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"participation\":50,\"reason\":\"x\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/lendings/recommendations")).andExpect(status().isUnauthorized());
        }

        @Test
        void neverRecommendsWhatCannotBeBorrowedNorWhatWasAlreadyBorrowed() throws Exception {
            copyEvent("BookCopyStatusChanged", POPULAR, POPULAR + "-1", "LOST", 2);
            copyEvent("BookCopyStatusChanged", POPULAR, POPULAR + "-2", "LOST", 2);
            borrow(OTHER_READER, CHILDREN);
            borrow(READER_B, CHILDREN); // the two copies are lent
            borrow(READER, POPULAR_2);
            recommended(READER_USER, POPULAR_3, ISBN);
        }

        private void book(String isbn, String genre) {
            bookEvent("BOOK_CREATED", isbn, "Livro " + isbn, genre, 1);
            copyEvent("BookCopyAdded", isbn, isbn + "-1", "AVAILABLE", 1);
            copyEvent("BookCopyAdded", isbn, isbn + "-2", "AVAILABLE", 1);
        }

        private void borrow(String readerNumber, String isbn) throws Exception {
            mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isbn\":\"" + isbn + "\",\"readerNumber\":\"" + readerNumber + "\"}"))
                    .andExpect(status().isCreated());
        }

        private void recommended(String user, String... isbns) throws Exception {
            JsonNode body = objectMapper.readTree(mockMvc.perform(get("/api/lendings/recommendations")
                    .header("Authorization", reader(user))).andExpect(status().isOk()).andReturn().getResponse()
                    .getContentAsString());
            assertThat(body.path("items").findValuesAsText("isbn")).containsExactly(isbns);
        }

        private Exposure exposure(String readerNumber) {
            return exposureRepository.findById("lending-recommendations#1:" + readerNumber).orElseThrow();
        }

        private ResultActions start(int participation, boolean aaTest) throws Exception {
            return mockMvc.perform(post(RUNS).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"participation\":" + participation
                            + ",\"aaTest\":" + aaTest + ",\"reason\":\"test\"}"));
        }

        private ResultActions decide(int run, String decision, String reason) throws Exception {
            return mockMvc.perform(patch(RUNS + "/" + run).header("Authorization", librarian())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"decision\":\"" + decision + "\",\"reason\":\"" + reason + "\"}"));
        }

        private ResultActions results(int run) throws Exception {
            return mockMvc.perform(get(RUNS + "/" + run + "/results").header("Authorization", librarian()))
                    .andExpect(status().isOk());
        }
    }

    // ---------------------------------------------------------------- helpers

    private void createLending(String readerNumber) throws Exception {
        mockMvc.perform(post("/api/lendings").header("Authorization", librarian())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"" + ISBN + "\",\"readerNumber\":\"" + readerNumber + "\"}"))
                .andExpect(status().isCreated());
    }

    private OutboxEvent singleEvent(String eventType) {
        List<OutboxEvent> events = outboxRepository.findAll();
        assertThat(events).extracting(OutboxEvent::getEventType).containsExactly(eventType);
        return events.get(0);
    }

    private JsonNode payload(OutboxEvent event) {
        try {
            return objectMapper.readTree(event.getPayload()).path("payload");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private pt.psoft.g1.psoftg1.shared.outbox.DomainEventEnvelope<JsonNode> parse(String raw) {
        return new pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser(objectMapper).parse(raw);
    }

    private void bookEvent(String type, String isbn, String title, String genre, long version) {
        replicaConsumer.onCatalogMessage(bookJson(UUID.randomUUID(), type, isbn, title, genre, version));
    }

    private static String bookJson(UUID eventId, String type, String isbn, String title, String genre, long version) {
        return String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"payload\":{\"isbn\":\"%s\",\"title\":\"%s\","
                + "\"genre\":\"%s\",\"authorIds\":[1],\"version\":%d}}", eventId, type, isbn, title, genre, version);
    }

    private void copyEvent(String type, String copyId, String copyStatus, long version) {
        copyEvent(type, ISBN, copyId, copyStatus, version);
    }

    private void copyEvent(String type, String isbn, String copyId, String copyStatus, long version) {
        replicaConsumer.onCatalogMessage(String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"payload\":{"
                        + "\"isbn\":\"%s\",\"copyId\":\"%s\",\"status\":\"%s\",\"version\":%d}}",
                UUID.randomUUID(), type, isbn, copyId, copyStatus, version));
    }

    private void readerEvent(String type, String readerNumber, String username, String membership, boolean blocked,
            Instant occurredAt) {
        replicaConsumer.onReaderMessage(String.format("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"occurredAt\":\"%s\","
                        + "\"payload\":{\"readerNumber\":\"%s\",\"username\":\"%s\",\"fullName\":\"Ana Silva\","
                        + "\"membershipStatus\":\"%s\",\"blockedForLending\":%s}}",
                UUID.randomUUID(), type, occurredAt, readerNumber, username, membership, blocked));
    }

    private String librarian() {
        return "Bearer " + jwt("1,maria@gmail.com", "LIBRARIAN");
    }

    private String reader(String username) {
        return "Bearer " + jwt("2," + username, "READER");
    }

    private String jwt(String subject, String roles) {
        JWK jwk = new RSAKey.Builder(rsaPublicKey).privateKey(rsaPrivateKey).build();
        JWKSource<SecurityContext> jwks = new ImmutableJWKSet<>(new JWKSet(jwk));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("example.io")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .subject(subject)
                .claim("roles", roles)
                .build();
        return new NimbusJwtEncoder(jwks).encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }
}
