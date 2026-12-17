package com.fitsync.identity.application;

import com.fitsync.identity.domain.AccountStatus;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;

/**
 * Changes an account's role or status (FR-29). Administrators cannot change their own account, so the system always
 * keeps at least the administrator who is acting. A suspended account cannot sign in or renew its session,
 * and the tokens it already has stop working at once; a changed role asks for a new token in the same way.
 */
public final class AdministerUserHandler implements CommandHandler<AdministerUserCommand, Result<AdminUserView>> {

    private final UserRepository users;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public AdministerUserHandler(UserRepository users, DomainEventDispatcher events, Clock clock) {
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<AdministerUserCommand> commandType() {
        return AdministerUserCommand.class;
    }

    @Override
    public Result<AdminUserView> handle(AdministerUserCommand command) {
        if (command.adminId().equals(command.userId())) {
            return Result.failure(IdentityErrors.ADMIN_SELF);
        }
        if ((command.role() == null && command.status() == null)
                || (command.role() != null && !isOneOf(command.role(), Role.values()))
                || (command.status() != null && !isOneOf(command.status(), AccountStatus.values()))) {
            return Result.failure(IdentityErrors.ADMIN_CHANGE_INVALID);
        }
        var found = users.findAllById(List.of(new UserId(command.userId()))).stream().findFirst();
        if (found.isEmpty()) {
            return Result.failure(IdentityErrors.USER_NOT_FOUND);
        }
        var user = found.get();
        if (command.role() != null) {
            user.changeRole(Role.valueOf(command.role()), clock.instant());
        }
        if (command.status() != null) {
            user.changeStatus(AccountStatus.valueOf(command.status()));
        }
        users.save(user);
        events.dispatchAll(user.pullDomainEvents());
        return Result.success(AdminUserView.of(user));
    }

    private static boolean isOneOf(String name, Enum<?>[] values) {
        return Arrays.stream(values).anyMatch(value -> value.name().equals(name));
    }
}
