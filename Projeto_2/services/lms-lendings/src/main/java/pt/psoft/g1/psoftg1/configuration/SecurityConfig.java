package pt.psoft.g1.psoftg1.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;
import pt.psoft.g1.psoftg1.shared.model.Role;

import java.security.interfaces.RSAPublicKey;

import static java.lang.String.format;

/**
 * Stateless resource server: JWTs from lms-authnusers are validated locally with its public key, so lending requests do
 * not depend on lms-authnusers being up (ASR-AVAIL). The rules are the ones of the P1 monolith for /api/lendings, so the
 * clients keep the same permissions after the route moves to this service (ASR-COMPAT).
 */
@EnableWebSecurity
@Configuration
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
public class SecurityConfig {

    @Value("${jwt.public.key}")
    private RSAPublicKey rsaPublicKey;

    @Value("${springdoc.api-docs.path:/api-docs}")
    private String restApiDocPath;

    @Value("${springdoc.swagger-ui.path:/swagger-ui}")
    private String swaggerPath;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable());
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                .accessDeniedHandler(new BearerTokenAccessDeniedHandler()));

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(format("%s/**", restApiDocPath)).permitAll()
                .requestMatchers(format("%s/**", swaggerPath)).permitAll()
                .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                .requestMatchers("/api/lendings/features/**").hasAnyRole(Role.ADMIN, Role.LIBRARIAN)
                .requestMatchers("/api/lendings/experiments/**").hasAnyRole(Role.ADMIN, Role.LIBRARIAN)
                .requestMatchers(HttpMethod.GET, "/api/lendings/recommendations")
                    .hasAnyRole(Role.READER, Role.LIBRARIAN)
                .requestMatchers(HttpMethod.GET, "/api/lendings/overdue").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.GET, "/api/lendings/avgDuration").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.POST, "/api/lendings/search").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.GET, "/api/lendings/losses/{sagaId}").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.POST, "/api/lendings/{year}/{seq}/loss").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.GET, "/api/lendings/{year}/{seq}")
                    .hasAnyRole(Role.READER, Role.LIBRARIAN)
                .requestMatchers(HttpMethod.POST, "/api/lendings").hasRole(Role.LIBRARIAN)
                .requestMatchers(HttpMethod.PATCH, "/api/lendings/{year}/{seq}").hasRole(Role.READER)
                .requestMatchers(HttpMethod.POST, "/api/lendings/{year}/{seq}/renew")
                    .hasAnyRole(Role.READER, Role.LIBRARIAN)
                .requestMatchers("/api/admin/lending-policies/**").hasAnyRole(Role.ADMIN, Role.LIBRARIAN)
                .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withPublicKey(this.rsaPublicKey).build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
