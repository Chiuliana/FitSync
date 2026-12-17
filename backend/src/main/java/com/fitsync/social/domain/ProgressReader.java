package com.fitsync.social.domain;

import java.util.List;
import java.util.Optional;

/**
 * <b>Proxy pattern – the Subject.</b> Reads a client's progress, one part at a time (FR-20). Two classes implement
 * it: the real reader, which fetches the data from Body Metrics and Training, and {@link PrivacyProgressProxy}, which
 * stands in front of it and lets through only what the client's privacy settings allow. Whoever asks for progress
 * gets a {@code ProgressReader} from {@link ProgressReaders} and does not need to know that a proxy answers.
 */
public interface ProgressReader {

    /** The client's latest weigh-in; visible but empty when they never weighed in. */
    ProgressPart<Optional<WeightProgress>> latestWeight(UserId owner);

    /** The client's recently completed workouts, the most recent first. */
    ProgressPart<List<WorkoutProgress>> recentWorkouts(UserId owner);
}
