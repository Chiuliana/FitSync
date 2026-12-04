package com.fitsync.identity.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * GDPR (FR-30): the account and the profile. The password hash and refresh tokens are never exported; erasing the
 * account takes the profile and the refresh tokens with it (ON DELETE CASCADE). Run last, see {@code GdprHandlers}.
 */
@Component
class IdentityPersonalData implements PersonalData {

    static final String MODULE = "identity";

    private final JdbcClient jdbc;

    IdentityPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return MODULE;
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("account", jdbc.sql("SELECT id, email, role, status, registered_at FROM identity.user_account WHERE id = ?")
                .param(userId).query().listOfRows());
        data.put("profile", jdbc.sql("SELECT * FROM identity.profile WHERE user_id = ?").param(userId).query().listOfRows());
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM identity.user_account WHERE id = ?").param(userId).update();
    }
}
