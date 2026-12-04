package com.fitsync.social.infrastructure;

import com.fitsync.social.domain.DataType;
import com.fitsync.social.domain.PrivacySettings;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.Visibility;
import java.util.EnumMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores privacy settings in PostgreSQL, schema {@code social}, one row per client and kind of data. Nothing is
 * written when an account is created: a missing row simply means the default level, {@code PRIVATE}.
 */
@Component
class JpaPrivacySettingsRepository implements PrivacySettingsRepository {

    private final PrivacySettingJpaRepository jpa;

    JpaPrivacySettingsRepository(PrivacySettingJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public PrivacySettings findByUser(UserId user) {
        var stored = new EnumMap<DataType, Visibility>(DataType.class);
        for (var row : jpa.findByUserId(user.value())) {
            stored.put(DataType.valueOf(row.getDataType()), Visibility.valueOf(row.getVisibility()));
        }
        return PrivacySettings.reconstitute(user, stored);
    }

    @Override
    @Transactional
    public void save(PrivacySettings settings) {
        var user = settings.userId().value();
        jpa.saveAll(settings.levels().entrySet().stream()
                .map(level -> new PrivacySettingJpaEntity(user, level.getKey().name(), level.getValue().name()))
                .toList());
    }
}
