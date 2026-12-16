package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Accepts a token only while it still describes its account (NFR-01): the account exists, is not suspended and has the
 * role the token says. A signed token alone would stay valid until it expires, so a deleted or suspended user could go
 * on for up to 15 minutes. The price is one read by primary key per request. After a role change the app renews the
 * session by itself (the answer is 401) and goes on with the new role.
 */
final class CurrentAccountValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2TokenValidatorResult OUTDATED = OAuth2TokenValidatorResult.failure(
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The token no longer matches an active account", null));

    private final UserRepository users;

    CurrentAccountValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        var roles = token.getClaimAsStringList(JwtAccessTokenIssuer.ROLES_CLAIM);
        var id = new UserId(UUID.fromString(token.getSubject()));
        return users.findAllById(List.of(id)).stream()
                .filter(User::isActive)
                .anyMatch(user -> List.of(user.role().name()).equals(roles))
                ? OAuth2TokenValidatorResult.success() : OUTDATED;
    }
}
