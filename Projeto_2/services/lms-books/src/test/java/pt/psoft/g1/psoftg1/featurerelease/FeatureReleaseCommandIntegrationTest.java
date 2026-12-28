package pt.psoft.g1.psoftg1.featurerelease;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pt.psoft.g1.psoftg1.TestData;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.services.AuthorService;
import pt.psoft.g1.psoftg1.authormanagement.services.CreateAuthorRequest;
import pt.psoft.g1.psoftg1.bookmanagement.services.BookService;
import pt.psoft.g1.psoftg1.bookmanagement.services.CreateBookRequest;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;
import pt.psoft.g1.psoftg1.shared.events.CatalogSnapshotService;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEvent;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxEventRepository;

/**
 * The command side of the beta release (ISSUE-22 / #51) on H2: a librarian changes the stage and the audiences
 * through the admin API (202, never a redeploy), every change leaves through the Outbox as FeatureReleaseChanged
 * with its version, the snapshot republishes it, and the feedback channel accepts only users who see the feature.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FeatureReleaseCommandIntegrationTest {

    private static final String API = "/api/admin/features/related-books";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private CatalogSnapshotService snapshotService;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private BookService bookService;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private MeterRegistry meterRegistry;

    private String isbn;

    @BeforeEach
    void aBook() {
        Author author = authorService.create(new CreateAuthorRequest("Autora Beta", "Bio", null, null));
        CreateBookRequest request = new CreateBookRequest();
        request.setTitle("Livro da beta");
        request.setGenre(genreRepository.findByString("Beta").orElseGet(() -> genreRepository.save(new Genre("Beta")))
                .toString());
        request.setAuthors(List.of(author.getAuthorNumber()));
        isbn = TestData.randomIsbn13();
        bookService.create(request, isbn);
    }

    @Test
    void aStageChangeIsAcceptedAndPublishedThroughTheOutboxWithItsVersion() throws Exception {
        int before = events().size();

        JsonNode body = body(change("{\"stage\":\"BETA\",\"internalUsers\":[\"Maria@Gmail.com\"],"
                + "\"betaUsers\":[\"joao@gmail.com\"],\"reason\":\"beta for one reader\"}", librarian())
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", endsWith(API)))
                .andExpect(jsonPath("$.stage").value("BETA"))
                .andExpect(jsonPath("$.internalUsers", contains("maria@gmail.com")))
                .andExpect(jsonPath("$.betaUsers", contains("joao@gmail.com")))
                .andExpect(jsonPath("$.changedBy").value("maria@gmail.com")));
        long version = body.get("version").asLong();

        List<OutboxEvent> events = events();
        assertThat(events).hasSize(before + 1);
        OutboxEvent event = events.stream().filter(e -> version == payloadVersion(e)).findFirst().orElseThrow();
        assertThat(event.getRoutingKey()).isEqualTo("books.feature.release.changed");
        JsonNode envelope = objectMapper.readTree(event.getPayload());
        assertThat(envelope.get("producer").asText()).isEqualTo("lms-books");
        assertThat(envelope.at("/payload/feature").asText()).isEqualTo("related-books");
        assertThat(envelope.at("/payload/stage").asText()).isEqualTo("BETA");
        assertThat(envelope.at("/payload/betaUsers/0").asText()).isEqualTo("joao@gmail.com");
        assertThat(envelope.at("/payload/reason").asText()).isEqualTo("beta for one reader");
        assertThat(envelope.at("/payload/version").asLong()).isEqualTo(version);

        JsonNode next = body(change("{\"stage\":\"GENERAL\"}", librarian()).andExpect(status().isAccepted()));
        assertThat(next.get("version").asLong()).isGreaterThan(version);
        assertThat(next.get("betaUsers")).isEmpty();
    }

    @Test
    void invalidChangesAndChangesByReadersAreRefusedWithoutAnEvent() throws Exception {
        int before = events().size();
        change("{\"stage\":\"BETA\",\"betaUsers\":[\"not-an-email\"]}", librarian()).andExpect(status().isBadRequest());
        change("{\"internalUsers\":[]}", librarian()).andExpect(status().isBadRequest());
        change("{\"stage\":\"EVERYONE\"}", librarian()).andExpect(status().isBadRequest());
        change("{\"stage\":\"GENERAL\"}", reader("joao@gmail.com")).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/features/unknown").with(librarian()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"stage\":\"GENERAL\"}")).andExpect(status().isNotFound());
        assertThat(events()).hasSize(before);
    }

    @Test
    void theSnapshotRepublishesTheReleaseSoARebuiltReadModelKeepsTheStage() throws Exception {
        change("{\"stage\":\"INTERNAL\",\"internalUsers\":[\"maria@gmail.com\"]}", librarian())
                .andExpect(status().isAccepted());
        int before = events().size();
        assertThat(snapshotService.republishAll().featureReleases()).isPositive();
        assertThat(events()).hasSize(before + 1);
    }

    @Test
    void onlyUsersWhoSeeTheFeatureCanGiveFeedback() throws Exception {
        change("{\"stage\":\"BETA\",\"internalUsers\":[\"maria@gmail.com\"],\"betaUsers\":[\"joao@gmail.com\"]}",
                librarian()).andExpect(status().isAccepted());
        double before = feedbackCount("beta");

        feedback(isbn, "{\"useful\":true}", reader("joao@gmail.com")).andExpect(status().isNoContent());
        feedback(isbn, "{\"useful\":true}", reader("pedro@gmail.com")).andExpect(status().isNotFound());
        feedback(isbn, "{}", reader("joao@gmail.com")).andExpect(status().isBadRequest());
        feedback("9780000000002", "{\"useful\":false}", reader("joao@gmail.com")).andExpect(status().isNotFound());
        assertThat(feedbackCount("beta")).isEqualTo(before + 1);

        change("{\"stage\":\"OFF\"}", librarian()).andExpect(status().isAccepted());
        feedback(isbn, "{\"useful\":true}", reader("joao@gmail.com")).andExpect(status().isNotFound());
    }

    private double feedbackCount(String cohort) {
        var counter = meterRegistry.find("lms.feature.feedback").tags("cohort", cohort, "useful", "true").counter();
        return counter == null ? 0 : counter.count();
    }

    private ResultActions change(String json, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(put(API).with(user).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions feedback(String book, String json, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(post("/api/books/" + book + "/related/feedback").with(user)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private JsonNode body(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private long payloadVersion(OutboxEvent event) {
        try {
            return objectMapper.readTree(event.getPayload()).at("/payload/version").asLong(-1);
        } catch (Exception e) {
            return -1;
        }
    }

    private List<OutboxEvent> events() {
        return outboxEventRepository.findByEventTypeOrderByCreatedAtAsc("FeatureReleaseChanged").stream()
                .filter(e -> e.getAggregateId().equals("related-books")).toList();
    }

    private static RequestPostProcessor librarian() {
        return jwt().jwt(j -> j.subject("1,maria@gmail.com")).authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"));
    }

    private static RequestPostProcessor reader(String username) {
        return jwt().jwt(j -> j.subject("7," + username)).authorities(new SimpleGrantedAuthority("ROLE_READER"));
    }
}
