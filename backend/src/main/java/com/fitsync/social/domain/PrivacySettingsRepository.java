package com.fitsync.social.domain;

/** Stores each client's privacy settings (FR-20). */
public interface PrivacySettingsRepository {

    /** The client's settings; a client who never saved any gets {@link PrivacySettings#defaultsFor the defaults}. */
    PrivacySettings findByUser(UserId user);

    /** Stores every level of the settings, replacing the ones stored before. */
    void save(PrivacySettings settings);
}
