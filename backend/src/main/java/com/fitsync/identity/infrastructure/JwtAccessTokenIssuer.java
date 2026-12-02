package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccessToken;
import com.fitsync.identity.domain.AccessTokenIssuer;
import com.fitsync.identity.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements the {@link AccessTokenIssuer} port with signed JWTs (NFR-01).
 * <p>
 * The token says who the user is ({@code sub}), what they may do ({@code roles}) and until when it is valid
 * ({@code exp}, 15 minutes). It is signed with the secret key, so the backend can later check that nobody
 * changed it, without storing any session.
 */
@Component
class JwtAccessTokenIssuer implements AccessTokenIssuer {

    static final String ROLES_CLAIM = "roles";
    static final String EMAIL_CLAIM = "email";

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    JwtAccessTokenIssuer(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public AccessToken issue(User user) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS); // JWT times are in whole seconds
        Instant expiresAt = now.plus(properties.accessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.id().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(EMAIL_CLAIM, user.email().value())
                .claim(ROLES_CLAIM, List.of(user.role().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, expiresAt);
    }
}
