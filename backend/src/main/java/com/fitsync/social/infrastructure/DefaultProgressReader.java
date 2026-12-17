package com.fitsync.social.infrastructure;

import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.social.domain.ProgressPart;
import com.fitsync.social.domain.ProgressReader;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.WeightProgress;
import com.fitsync.social.domain.WorkoutProgress;
import com.fitsync.training.contracts.PersonalRecords;
import com.fitsync.training.contracts.Workouts;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * <b>Proxy pattern – the Real Subject.</b> Fetches a client's progress through the public contracts of Body Metrics
 * ({@code BodyWeights}) and Training ({@code Workouts}, {@code PersonalRecords}). It knows nothing about privacy and
 * always answers with the data, so it is not a Spring bean: {@link SocialConfiguration} hands the only one to
 * {@link com.fitsync.social.domain.ProgressReaders}, which keeps it behind the proxy.
 */
class DefaultProgressReader implements ProgressReader {

    /** How far back "recent" workouts go. */
    static final Duration RECENT = Duration.ofDays(30);

    private final BodyWeights bodyWeights;
    private final Workouts workouts;
    private final PersonalRecords records;
    private final Clock clock;

    DefaultProgressReader(BodyWeights bodyWeights, Workouts workouts, PersonalRecords records, Clock clock) {
        this.bodyWeights = bodyWeights;
        this.workouts = workouts;
        this.records = records;
        this.clock = clock;
    }

    @Override
    public ProgressPart<Optional<WeightProgress>> latestWeight(UserId owner) {
        return ProgressPart.visible(bodyWeights.latest(owner.value())
                .map(latest -> new WeightProgress(latest.date(), latest.kg(), latest.average7dKg())));
    }

    @Override
    public ProgressPart<List<WorkoutProgress>> recentWorkouts(UserId owner) {
        var since = clock.instant().minus(RECENT);
        var recordsByWorkout = records.standingRecordsByWorkout(owner.value(), since);
        return ProgressPart.visible(workouts.completedSince(owner.value(), since).stream()
                .map(w -> new WorkoutProgress(w.id(), w.completedAt(), w.exercises(), w.workingSets(), w.volumeKg(),
                        recordsByWorkout.getOrDefault(w.id(), 0)))
                .toList());
    }
}
