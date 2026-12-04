package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;

/**
 * Converts between the domain {@link User} and its database shape {@link UserJpaEntity}.
 * <p>
 * Hand-written on purpose (see the specification, section 5): a {@code User} can only be created through
 * {@code register} (new accounts, with rules and an event) or {@code reconstitute} (stored accounts).
 * Calling {@code reconstitute} explicitly here keeps that visible, where a generated mapper would hide it.
 */
final class UserMapper {

    static UserJpaEntity toEntity(User user) {
        return new UserJpaEntity(
                user.id().value(),
                user.email().value(),
                user.passwordHash().value(),
                user.role().name(),
                user.registeredAt(),
                user.status().name());
    }

    static User toDomain(UserJpaEntity entity) {
        return User.reconstitute(
                new UserId(entity.getId()),
                new Email(entity.getEmail()),
                new PasswordHash(entity.getPasswordHash()),
                Role.valueOf(entity.getRole()),
                entity.getRegisteredAt(),
                AccountStatus.valueOf(entity.getStatus()));
    }

    private UserMapper() {
    }
}
