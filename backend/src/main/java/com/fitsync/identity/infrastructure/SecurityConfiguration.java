package com.fitsync.identity.infrastructure;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.fitsync.identity.domain.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Who may call what (NFR-01, NFR-02). The Identity module owns authentication for the whole API.
 * <ul>
 *   <li>Open to everyone: registration, login, the health check and the API documentation (NFR-11). The
 *       documentation lists the endpoints, never data; each endpoint still needs its token.</li>
 *   <li>Everything else needs a valid access token in the {@code Authorization: Bearer ...} header:
 *       correct signature, not expired, issued by FitSync, and the account is still active with the same
 *       role. Otherwise the answer is 401.</li>
 *   <li>Stateless: no server session; every request carries its own token.</li>
 *   <li>CSRF protection is off because no cookie authenticates the user: a browser never attaches the
 *       {@code Authorization} header by itself, so another site cannot make it send one.</li>
 * </ul>
 * The {@code roles} claim becomes Spring authorities ({@code ROLE_CLIENT}, {@code ROLE_COACH}, {@code ROLE_ADMIN}),
 * so endpoints can be restricted per role (FR-02). {@code @EnableMethodSecurity} lets each module state its own
 * rule next to its endpoints, e.g. {@code @PreAuthorize("hasRole('CLIENT')")} on a controller; a logged-in user
 * without the role gets 403.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(JwtProperties.class)
@EnableMethodSecurity
class SecurityConfiguration {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html",
                                "/swagger-ui/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties properties) {
        if (properties.usesDevelopmentSecret()) {
            log.warn("Using the development JWT secret: set FITSYNC_SECURITY_JWT_SECRET before any real deployment");
        }
        return new NimbusJwtEncoder(new ImmutableSecret<>(properties.secretKey()));
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties, UserRepository users) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(properties.secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Checks the expiry (with 60 s tolerance for clock differences) and that FitSync issued the token; only then
        // that the account is still the one the token describes.
        var issued = JwtValidators.createDefaultWithIssuer(properties.issuer());
        var current = new CurrentAccountValidator(users);
        decoder.setJwtValidator(token -> {
            var result = issued.validate(token);
            return result.hasErrors() ? result : current.validate(token);
        });
        return decoder;
    }

    /** Turns the token's {@code roles} claim into Spring authorities: ["COACH"] → ROLE_COACH. */
    static JwtAuthenticationConverter jwtAuthenticationConverter() {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(JwtAccessTokenIssuer.ROLES_CLAIM);
        authorities.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
