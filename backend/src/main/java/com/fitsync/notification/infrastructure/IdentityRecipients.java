package com.fitsync.notification.infrastructure;

import com.fitsync.identity.contracts.Accounts;
import com.fitsync.notification.domain.Recipients;
import com.fitsync.notification.domain.UserId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implements {@link Recipients} with Identity's public {@code Accounts} contract. */
@Component
class IdentityRecipients implements Recipients {

    private final Accounts accounts;

    IdentityRecipients(Accounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public Optional<String> emailOf(UserId user) {
        return Optional.ofNullable(accounts.emailsOf(List.of(user.value())).get(user.value()));
    }
}
