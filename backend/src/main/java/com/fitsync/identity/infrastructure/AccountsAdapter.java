package com.fitsync.identity.infrastructure;

import com.fitsync.identity.contracts.Accounts;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.Result;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Implements Identity's public {@link Accounts} contract over the user repository. */
@Component
class AccountsAdapter implements Accounts {

    private final UserRepository users;

    AccountsAdapter(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<UUID> findClientByEmail(String email) {
        if (!(Email.parse(email) instanceof Result.Success<Email>(var valid))) {
            return Optional.empty();
        }
        return users.findByEmail(valid).filter(user -> user.role() == Role.CLIENT).map(user -> user.id().value());
    }

    @Override
    public Map<UUID, String> emailsOf(Collection<UUID> userIds) {
        return users.findAllById(userIds.stream().distinct().map(UserId::new).toList()).stream()
                .collect(Collectors.toMap(user -> user.id().value(), (User user) -> user.email().value()));
    }
}
