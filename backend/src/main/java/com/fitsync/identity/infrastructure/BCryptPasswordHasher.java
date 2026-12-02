package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements the {@link PasswordHasher} port with BCrypt (NFR-01).
 * <p>
 * BCrypt is one-way, adds a random salt (the same password gives a different hash every time) and is
 * deliberately slow, which makes guessing passwords from a stolen database impractical.
 */
@Component
class BCryptPasswordHasher implements PasswordHasher {

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @Override
    public PasswordHash hash(Password password) {
        return new PasswordHash(bcrypt.encode(password.value()));
    }

    @Override
    public boolean matches(Password password, PasswordHash hash) {
        return bcrypt.matches(password.value(), hash.value());
    }
}
