package com.fitsync.social.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * One client's privacy settings (FR-20): a {@link Visibility} for every {@link DataType}. A client who never changed
 * anything shares nothing: every kind of data starts {@link Visibility#PRIVATE}, so a new account is safe by default
 * (NFR-02). The aggregate's id is the client's id, because each client has exactly one set of settings.
 */
public final class PrivacySettings extends AggregateRoot<UserId> {

    /** The level of every kind of data until the client chooses another one. */
    public static final Visibility DEFAULT = Visibility.PRIVATE;

    private final EnumMap<DataType, Visibility> levels = new EnumMap<>(DataType.class);

    private PrivacySettings(UserId user, Map<DataType, Visibility> chosen) {
        super(Objects.requireNonNull(user, "user must not be null"));
        for (DataType type : DataType.values()) {
            levels.put(type, DEFAULT);
        }
        chosen.forEach(this::change);
    }

    /** The settings of a client who has not chosen anything yet: everything private. */
    public static PrivacySettings defaultsFor(UserId user) {
        return new PrivacySettings(user, Map.of());
    }

    /** Settings rebuilt from storage; a kind of data with no stored level gets the default. */
    public static PrivacySettings reconstitute(UserId user, Map<DataType, Visibility> stored) {
        return new PrivacySettings(user, stored);
    }

    /** Who may see this kind of data. */
    public Visibility visibilityOf(DataType type) {
        return levels.get(Objects.requireNonNull(type, "type must not be null"));
    }

    /** Sets who may see this kind of data; the other kinds keep their levels. */
    public void change(DataType type, Visibility visibility) {
        levels.put(Objects.requireNonNull(type, "type must not be null"),
                Objects.requireNonNull(visibility, "visibility must not be null"));
    }

    /** Every kind of data with its level, in the order of {@link DataType}; read-only. */
    public Map<DataType, Visibility> levels() {
        return Collections.unmodifiableMap(new EnumMap<>(levels));
    }

    public UserId userId() {
        return id();
    }
}
