package com.fitsync.coaching.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.identity.contracts.Accounts;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Coaching finds clients and emails only through Identity's contract. */
class IdentityUserDirectoryTest {

    private static final UUID ANA = UUID.randomUUID();

    private final IdentityUserDirectory directory = new IdentityUserDirectory(new Accounts() {
        @Override
        public Optional<UUID> findClientByEmail(String email) {
            return "ana@example.com".equals(email) ? Optional.of(ANA) : Optional.empty();
        }

        @Override
        public Map<UUID, String> emailsOf(Collection<UUID> userIds) {
            return userIds.contains(ANA) ? Map.of(ANA, "ana@example.com") : Map.of();
        }
    });

    @Test
    void translatesIdentitysAnswers() {
        assertThat(directory.findClientByEmail("ana@example.com")).hasValue(new ClientId(ANA));
        assertThat(directory.findClientByEmail("nobody@example.com")).isEmpty();
        assertThat(directory.emailsOf(Set.of(ANA, UUID.randomUUID()))).isEqualTo(Map.of(ANA, "ana@example.com"));
    }
}
