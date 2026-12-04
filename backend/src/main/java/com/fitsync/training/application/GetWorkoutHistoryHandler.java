package com.fitsync.training.application;

import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Lists the client's own completed workouts (FR-08), newest first, each with its exercises and sets, so the app can
 * show what was done on a day and open any workout. Only the client's own workouts are read (NFR-02).
 */
public final class GetWorkoutHistoryHandler {

    public static final int DEFAULT_DAYS = 90;
    public static final int MAX_DAYS = 365;

    private final WorkoutSessionRepository sessions;
    private final Clock clock;

    public GetWorkoutHistoryHandler(WorkoutSessionRepository sessions, Clock clock) {
        this.sessions = sessions;
        this.clock = clock;
    }

    public List<WorkoutView> handle(GetWorkoutHistoryQuery query) {
        int days = Math.clamp(query.days(), 1, MAX_DAYS);
        Instant since = clock.instant().minus(Duration.ofDays(days));
        return sessions.findCompletedSince(new ClientId(query.clientId()), since).stream()
                .sorted(Comparator.comparing((WorkoutSession session) -> session.completedAt().orElseThrow()).reversed())
                .map(WorkoutView::of)
                .toList();
    }
}
