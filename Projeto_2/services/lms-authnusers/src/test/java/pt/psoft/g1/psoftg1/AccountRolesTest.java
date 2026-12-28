package pt.psoft.g1.psoftg1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.usermanagement.model.Role;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The public registration only opens reader accounts. */
@SpringBootTest
@AutoConfigureMockMvc
class AccountRolesTest {

    private static final String PASSWORD = "StrongPass1!";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @MockBean
    private RabbitTemplate rabbitTemplate;

    @ParameterizedTest
    @ValueSource(strings = { "\"LIBRARIAN\"", "\"ADMIN\"", "\"OTHER\"", "null" })
    void publicRegistrationRefusesEveryRoleButReader(String role) throws Exception {
        String username = newUsername();

        mockMvc.perform(account(post("/api/public/register"), username, role)).andExpect(status().isBadRequest());

        assertTrue(userRepository.findByUsername(username).isEmpty());
    }

    @Test
    @Transactional // the authorities are loaded lazily
    void publicRegistrationOpensReaderAccounts() throws Exception {
        String username = newUsername();

        mockMvc.perform(account(post("/api/public/register"), username, "\"READER\"")).andExpect(status().isOk());

        assertEquals(Set.of(new Role(Role.READER)), userRepository.findByUsername(username).orElseThrow().getAuthorities());
    }

    private static MockHttpServletRequestBuilder account(MockHttpServletRequestBuilder request, String username,
            String role) {
        return request.contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"" + username
                + "\",\"password\":\"" + PASSWORD + "\",\"name\":\"Ana Silva\",\"role\":" + role + "}");
    }

    private static String newUsername() {
        return "user." + UUID.randomUUID().toString().substring(0, 8) + "@mail.com";
    }
}
