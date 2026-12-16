package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/** NFR-01: what a token contains, that it expires after 15 minutes, and which tokens are refused. */
class JwtAccessTokenIssuerTest {

    private static final String SECRET = "test-secret-with-at-least-thirty-two-bytes!";
    private static final JwtProperties PROPERTIES = new JwtProperties(SECRET, "fitsync", Duration.ofMinutes(15), Duration.ofDays(7));
    private static final User ANA = User.reconstitute(UserId.newId(), new Email("ana@example.com"),
            new PasswordHash("hash"), Role.COACH, Instant.parse("2026-12-01T09:00:00Z"), AccountStatus.ACTIVE);

    private final SecurityConfiguration security = new SecurityConfiguration();
    private final UserRepository users = mock(UserRepository.class);
    private final JwtDecoder decoder = security.jwtDecoder(PROPERTIES, users);

    @BeforeEach
    void anaHasAnActiveAccount() {
        when(users.findAllById(List.of(ANA.id()))).thenReturn(List.of(ANA));
    }

    private JwtAccessTokenIssuer issuerAt(Instant now, JwtProperties properties) {
        return new JwtAccessTokenIssuer(security.jwtEncoder(properties), properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void theTokenSaysWhoTheUserIsWhatTheyMayDoAndExpiresAfter15Minutes() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        var token = issuerAt(now, PROPERTIES).issue(ANA);
        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo(ANA.id().toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo("ana@example.com");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("COACH");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("fitsync");
        assertThat(jwt.getIssuedAt()).isEqualTo(now);
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(Duration.ofMinutes(15))).isEqualTo(token.expiresAt());
    }

    @Test
    void anExpiredTokenIsRefused() {
        var issuedAnHourAgo = issuerAt(Instant.now().minus(Duration.ofHours(1)), PROPERTIES).issue(ANA);

        assertThatExceptionOfType(JwtException.class)
                .isThrownBy(() -> decoder.decode(issuedAnHourAgo.value()))
                .withMessageContaining("expired");
    }

    @Test
    void aTokenOfADeletedOrSuspendedAccountOrWithAnOldRoleIsRefused() {
        var token = issuerAt(Instant.now(), PROPERTIES).issue(ANA).value();
        assertThat(decoder.decode(token).getSubject()).isEqualTo(ANA.id().toString());

        for (var now : List.of(List.<User>of(), List.of(ana(Role.COACH, AccountStatus.SUSPENDED)),
                List.of(ana(Role.CLIENT, AccountStatus.ACTIVE)))) {
            when(users.findAllById(List.of(ANA.id()))).thenReturn(now);
            assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decoder.decode(token))
                    .withMessageContaining("no longer matches");
        }
    }

    private static User ana(Role role, AccountStatus status) {
        return User.reconstitute(ANA.id(), ANA.email(), ANA.passwordHash(), role,
                Instant.parse("2026-12-01T09:00:00Z"), status);
    }

    @Test
    void aTokenSignedWithAnotherKeyIsRefused() {
        var forger = new JwtProperties("a-different-secret-also-thirty-two-bytes!!", "fitsync", Duration.ofMinutes(15), Duration.ofDays(7));
        var forged = issuerAt(Instant.now(), forger).issue(ANA);

        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decoder.decode(forged.value()));
    }

    @Test
    void aTokenChangedAfterSigningIsRefused() {
        String token = issuerAt(Instant.now(), PROPERTIES).issue(ANA).value();
        String[] parts = token.split("\\.");
        // Replace the payload with one that claims the ADMIN role; the signature no longer matches.
        String tampered = parts[0] + "." + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"x\",\"roles\":[\"ADMIN\"],\"iss\":\"fitsync\"}".getBytes()) + "." + parts[2];

        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decoder.decode(tampered));
    }

    @Test
    void aTokenFromAnotherIssuerIsRefused() {
        var otherIssuer = new JwtProperties(SECRET, "someone-else", Duration.ofMinutes(15), Duration.ofDays(7));
        var token = issuerAt(Instant.now(), otherIssuer).issue(ANA);

        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decoder.decode(token.value()));
    }

    @Test
    void theRolesClaimBecomesSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").claim("roles", List.of("COACH")).build();

        var authentication = SecurityConfiguration.jwtAuthenticationConverter().convert(jwt);

        // Spring Security 7 also adds FACTOR_BEARER ("authenticated with a bearer token"); we check the roles only.
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .filteredOn(authority -> authority.startsWith("ROLE_"))
                .containsExactly("ROLE_COACH");
    }

    @Test
    void aSecretShorterThan32BytesIsRefusedAtStartup() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new JwtProperties("too-short", "fitsync", Duration.ofMinutes(15), Duration.ofDays(7)))
                .withMessageContaining("32 bytes");
    }

    @Test
    void theSecretNeverAppearsInLogs() {
        assertThat(PROPERTIES.toString()).doesNotContain(SECRET);
    }
}
