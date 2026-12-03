package com.fitsync.social.infrastructure;

import com.fitsync.identity.contracts.Accounts;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Social's {@link UserDirectory} with Identity's public {@code Accounts} contract. */
@Component
class SocialIdentityUserDirectory implements UserDirectory {

    private final Accounts accounts;

    SocialIdentityUserDirectory(Accounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public Optional<UserId> findClientByEmail(String email) {
        return accounts.findClientByEmail(email).map(UserId::new);
    }

    @Override
    public Map<UUID, String> emailsOf(Set<UUID> userIds) {
        return accounts.emailsOf(userIds);
    }
}
