package com.fitsync.identity.application;

import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHasher;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;

/**
 * Registers a new client or coach (FR-01, FR-02).
 * <p>
 * Steps, each of which can stop the chain with an error: valid email → valid password → known role →
 * email not taken → the domain accepts the role. Then the password is hashed, the user saved and the
 * recorded events dispatched. No Spring here: the handler is wired as a bean in {@code identity.infrastructure}.
 */
public final class RegisterUserHandler implements CommandHandler<RegisterUserCommand, Result<RegisteredUser>> {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public RegisterUserHandler(UserRepository users, PasswordHasher passwordHasher,
                               DomainEventDispatcher events, Clock clock) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<RegisterUserCommand> commandType() {
        return RegisterUserCommand.class;
    }

    @Override
    public Result<RegisteredUser> handle(RegisterUserCommand command) {
        return Email.parse(command.email()).flatMap(email ->
                Password.parse(command.password()).flatMap(password ->
                        Role.parse(command.role()).flatMap(role ->
                                register(email, password, role))));
    }

    private Result<RegisteredUser> register(Email email, Password password, Role role) {
        if (users.existsByEmail(email)) {
            return Result.failure(IdentityErrors.EMAIL_TAKEN);
        }
        return User.register(email, passwordHasher.hash(password), role, clock.instant())
                .map(user -> {
                    users.save(user);
                    events.dispatchAll(user.pullDomainEvents());
                    return new RegisteredUser(user.id().value(), user.email().value(), user.role().name());
                });
    }
}
