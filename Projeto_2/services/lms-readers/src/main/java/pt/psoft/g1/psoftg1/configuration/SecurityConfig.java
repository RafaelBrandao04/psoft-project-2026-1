package pt.psoft.g1.psoftg1.configuration;

import static java.lang.String.format;

import java.security.interfaces.RSAPublicKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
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
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import pt.psoft.g1.psoftg1.shared.model.Role;

/**
 * Stateless OAuth2 Resource Server security configuration for lms-readers.
 * Validates JWTs locally using the RSA public key (ASR-AVAIL: resilient to temporary lms-authnusers outages).
 */
@EnableWebSecurity
@Configuration
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
@EnableConfigurationProperties
public class SecurityConfig {

    @Value("${jwt.public.key}")
    private RSAPublicKey rsaPublicKey;

    @Value("${springdoc.api-docs.path:/api-docs}")
    private String restApiDocPath;

    @Value("${springdoc.swagger-ui.path:/swagger-ui}")
    private String swaggerPath;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http = http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable());
        http = http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http = http.exceptionHandling(
                exceptions -> exceptions.authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                        .accessDeniedHandler(new BearerTokenAccessDeniedHandler()));

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/").permitAll()
                .requestMatchers(format("%s/**", restApiDocPath)).permitAll()
                .requestMatchers(format("%s/**", swaggerPath)).permitAll()
                .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/readers").permitAll()
                .requestMatchers(HttpMethod.PATCH, "/api/readers").hasRole(Role.READER)
                .requestMatchers(HttpMethod.GET, "/api/readers").hasAnyRole(Role.READER, Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/readers/photo").hasRole(Role.READER)
                .requestMatchers(HttpMethod.DELETE, "/api/readers/photo").hasRole(Role.READER)
                .requestMatchers(HttpMethod.GET, "/api/readers/top5", "/api/readers/top5ByGenre")
                    .hasAnyRole(Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/readers/{year}/{seq}/lendings")
                    .hasAnyRole(Role.READER, Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/readers/{year}/{seq}/photo")
                    .hasAnyRole(Role.READER, Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/readers/{year}/{seq}/closure-requests")
                    .hasAnyRole(Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/readers/closure-requests/{sagaId}")
                    .hasAnyRole(Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/readers/{year}/{seq}")
                    .hasAnyRole(Role.LIBRARIAN, Role.ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/readers/search")
                    .hasAnyRole(Role.LIBRARIAN, Role.ADMIN)
                .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withPublicKey(this.rsaPublicKey).build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        jwtGrantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("ROLE_");

        final JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);
        return jwtAuthenticationConverter;
    }

    @Bean
    public CorsFilter corsFilter() {
        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        final CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.addAllowedOriginPattern("*");
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
