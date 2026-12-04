package com.fitsync.identity.application;

import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHasher;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.PersonalData;
import com.fitsync.sharedkernel.Result;
import java.util.Comparator;
import java.util.List;

/**
 * Deletes the account and everything every module keeps about it (FR-30, NFR-03), in one transaction: the command
 * dispatcher wraps it, so either all of it goes or nothing does. Identity goes last, because it holds the account.
 */
public final class DeleteAccountHandler implements CommandHandler<DeleteAccountCommand, Result<DeleteAccountCommand.Deleted>> {

    static final String IDENTITY = "identity";

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final List<PersonalData> modules;

    public DeleteAccountHandler(UserRepository users, PasswordHasher hasher, List<PersonalData> modules) {
        this.users = users;
        this.hasher = hasher;
        this.modules = modules.stream()
                .sorted(Comparator.comparing((PersonalData module) -> module.module().equals(IDENTITY))
                        .thenComparing(PersonalData::module))
                .toList();
    }

    @Override
    public Class<DeleteAccountCommand> commandType() {
        return DeleteAccountCommand.class;
    }

    @Override
    public Result<DeleteAccountCommand.Deleted> handle(DeleteAccountCommand command) {
        var user = users.findAllById(List.of(new UserId(command.userId()))).stream().findFirst();
        if (user.isEmpty()) {
            return Result.failure(IdentityErrors.USER_NOT_FOUND);
        }
        boolean confirmed = command.password() != null
                && hasher.matches(new Password(command.password()), user.get().passwordHash());
        if (!confirmed) {
            return Result.failure(IdentityErrors.PASSWORD_WRONG);
        }
        modules.forEach(module -> module.erase(command.userId()));
        return Result.success(new DeleteAccountCommand.Deleted(command.userId()));
    }
}
