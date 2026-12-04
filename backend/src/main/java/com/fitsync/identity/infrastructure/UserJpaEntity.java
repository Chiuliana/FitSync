package com.fitsync.identity.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * The database shape of a user: one row of {@code identity.user_account}.
 * <p>
 * It holds plain values and no rules; the domain {@code User} holds the rules. {@link UserMapper} converts
 * between the two, so JPA's needs (a no-argument constructor, mutable fields) never reach the domain.
 */
@Entity
@Table(name = "user_account", schema = "identity")
class UserJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 10)
    private String role;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    @Column(nullable = false, length = 10)
    private String status;

    /** Required by JPA. */
    protected UserJpaEntity() {
    }

    UserJpaEntity(UUID id, String email, String passwordHash, String role, Instant registeredAt, String status) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.registeredAt = registeredAt;
        this.status = status;
    }

    String getStatus() {
        return status;
    }

    UUID getId() {
        return id;
    }

    String getEmail() {
        return email;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    String getRole() {
        return role;
    }

    Instant getRegisteredAt() {
        return registeredAt;
    }
}
