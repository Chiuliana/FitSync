package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;

/**
 * A FitSync account (FR-01, FR-02): who the user is, how they prove it, and which role they have.
 * <p>
 * There are two ways to get a {@code User}:
 * <ul>
 *   <li>{@link #register} for a new account: it checks the rules and records {@link UserRegistered};</li>
 *   <li>{@link #reconstitute} for an existing account loaded from the database: no rules, no event,
 *       because the account was already valid when it was created.</li>
 * </ul>
 */
public final class User extends AggregateRoot<UserId> {

    private final Email email;
    private final PasswordHash passwordHash;
    private Role role;
    private final Instant registeredAt;
    private AccountStatus status;

    private User(UserId id, Email email, PasswordHash passwordHash, Role role, Instant registeredAt,
                 AccountStatus status) {
        super(id);
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.registeredAt = Objects.requireNonNull(registeredAt, "registeredAt must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public static Result<User> register(Email email, PasswordHash passwordHash, Role role, Instant now) {
        if (!role.canSelfRegister()) {
            return Result.failure(IdentityErrors.ROLE_NOT_SELF_REGISTRABLE);
        }
        var user = new User(UserId.newId(), email, passwordHash, role, now, AccountStatus.ACTIVE);
        user.registerEvent(new UserRegistered(user.id(), email, role, now));
        return Result.success(user);
    }

    public static User reconstitute(UserId id, Email email, PasswordHash passwordHash, Role role, Instant registeredAt,
                                    AccountStatus status) {
        return new User(id, email, passwordHash, role, registeredAt, status);
    }

    /** An active account, as every account was before FR-29. */
    public static User reconstitute(UserId id, Email email, PasswordHash passwordHash, Role role, Instant registeredAt) {
        return reconstitute(id, email, passwordHash, role, registeredAt, AccountStatus.ACTIVE);
    }

    /** An administrator gives the account another role (FR-29); it applies from the next sign-in. */
    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "newRole must not be null");
    }

    /** An administrator suspends or reactivates the account (FR-29). A suspended account cannot sign in. */
    public void changeStatus(AccountStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus, "newStatus must not be null");
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public AccountStatus status() {
        return status;
    }

    public Email email() {
        return email;
    }

    public PasswordHash passwordHash() {
        return passwordHash;
    }

    public Role role() {
        return role;
    }

    public Instant registeredAt() {
        return registeredAt;
    }
}
