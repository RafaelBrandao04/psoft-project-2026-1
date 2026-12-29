package pt.psoft.g1.psoftg1.auth.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import pt.psoft.g1.psoftg1.usermanagement.api.UserViewMapper;
import pt.psoft.g1.psoftg1.usermanagement.services.UserService;

/**
 * A failed login only means "wrong credentials" when the credentials were really checked. The authentication manager is
 * the real one, as in SecurityConfig: it is what wraps a database failure in an AuthenticationException.
 */
class LoginStatusTest {

    private static final String USERNAME = "maria@example.com";
    private static final String PASSWORD = "Correct-Passw0rd";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final UserDetailsService users = mock(UserDetailsService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        final DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(users);
        provider.setPasswordEncoder(passwordEncoder);

        mockMvc = MockMvcBuilders.standaloneSetup(new AuthApi(new ProviderManager(provider), mock(JwtEncoder.class),
                mock(UserViewMapper.class), mock(UserService.class))).build();
    }

    @Test
    void databaseUnavailableIsNotReportedAsWrongCredentials() throws Exception {
        when(users.loadUserByUsername(anyString()))
                .thenThrow(new CannotGetJdbcConnectionException("Connection is not available, request timed out"));

        login(PASSWORD).andExpect(status().isServiceUnavailable())
                .andExpect(header().doesNotExist(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        when(users.loadUserByUsername(USERNAME)).thenReturn(account(false));

        login("Wrong-Passw0rd").andExpect(status().isUnauthorized());
    }

    @Test
    void unknownUserIsUnauthorized() throws Exception {
        when(users.loadUserByUsername(USERNAME)).thenThrow(new UsernameNotFoundException("not found"));

        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountIsUnauthorized() throws Exception {
        when(users.loadUserByUsername(USERNAME)).thenReturn(account(true));

        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    private UserDetails account(final boolean disabled) {
        return User.withUsername(USERNAME).password(passwordEncoder.encode(PASSWORD)).roles("READER").disabled(disabled)
                .build();
    }

    private ResultActions login(final String password) throws Exception {
        return mockMvc.perform(post("/api/public/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(USERNAME, password)));
    }
}
