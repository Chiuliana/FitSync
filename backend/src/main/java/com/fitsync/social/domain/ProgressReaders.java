package com.fitsync.social.domain;

import java.util.Objects;

/**
 * Where a {@link ProgressReader} comes from (FR-20, NFR-02): always one for a given viewer, always with the
 * {@link PrivacyProgressProxy} in front. The real reader stays inside, and is nowhere else to be found, so a new use
 * case cannot read somebody's progress and forget the privacy check.
 */
public final class ProgressReaders {

    private final ProgressReader real;
    private final PrivacySettingsRepository settings;
    private final RelationshipResolver relationships;

    /** @param real the reader that fetches the data, with no privacy check */
    public ProgressReaders(ProgressReader real, PrivacySettingsRepository settings,
                           RelationshipResolver relationships) {
        this.real = Objects.requireNonNull(real, "real must not be null");
        this.settings = Objects.requireNonNull(settings, "settings must not be null");
        this.relationships = Objects.requireNonNull(relationships, "relationships must not be null");
    }

    /** The progress of any client, as {@code viewer} may see it. */
    public ProgressReader forViewer(UserId viewer) {
        return new PrivacyProgressProxy(real, viewer, settings, relationships);
    }
}
