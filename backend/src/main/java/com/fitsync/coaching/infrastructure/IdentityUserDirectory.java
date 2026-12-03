package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.identity.contracts.Accounts;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Adapter: implements Coaching's {@link UserDirectory} port by asking Identity's public {@link Accounts} contract. */
@Component
class IdentityUserDirectory implements UserDirectory {

    private final Accounts accounts;

    IdentityUserDirectory(Accounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public Optional<ClientId> findClientByEmail(String email) {
        return accounts.findClientByEmail(email).map(ClientId::new);
    }

    @Override
    public Map<UUID, String> emailsOf(Set<UUID> userIds) {
        return accounts.emailsOf(userIds);
    }
}
