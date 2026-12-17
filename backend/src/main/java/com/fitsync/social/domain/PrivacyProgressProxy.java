package com.fitsync.social.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * <b>Proxy pattern – the protection Proxy.</b> Stands in front of the real {@link ProgressReader} for one viewer and
 * checks, before each read, whether the client's {@link PrivacySettings} let this viewer see that kind of data
 * (FR-20, NFR-02). If they do, the call goes through to the real reader unchanged; if not, the answer is
 * {@link ProgressPart.Hidden} and the real reader is never called, so data the viewer may not see is not even loaded.
 * <p>
 * Why a Proxy: the privacy check stays in one place, in front of the data, instead of being repeated in every place
 * that reads progress; the real reader stays a plain data fetcher that knows nothing about privacy. Only
 * {@link ProgressReaders} creates it.
 */
public final class PrivacyProgressProxy implements ProgressReader {

    private final ProgressReader real;
    private final UserId viewer;
    private final PrivacySettingsRepository settings;
    private final RelationshipResolver relationships;

    /**
     * @param real   the reader that fetches the data
     * @param viewer the signed-in user who asks
     */
    PrivacyProgressProxy(ProgressReader real, UserId viewer, PrivacySettingsRepository settings,
                                RelationshipResolver relationships) {
        this.real = Objects.requireNonNull(real, "real must not be null");
        this.viewer = Objects.requireNonNull(viewer, "viewer must not be null");
        this.settings = Objects.requireNonNull(settings, "settings must not be null");
        this.relationships = Objects.requireNonNull(relationships, "relationships must not be null");
    }

    @Override
    public ProgressPart<Optional<WeightProgress>> latestWeight(UserId owner) {
        return mayView(owner, DataType.WEIGHT) ? real.latestWeight(owner) : ProgressPart.hidden();
    }

    @Override
    public ProgressPart<List<WorkoutProgress>> recentWorkouts(UserId owner) {
        return mayView(owner, DataType.WORKOUTS) ? real.recentWorkouts(owner) : ProgressPart.hidden();
    }

    private boolean mayView(UserId owner, DataType type) {
        var level = settings.findByUser(owner).visibilityOf(type);
        return level.allows(relationships.between(viewer, owner));
    }
}
