package com.fitsync.training.infrastructure;

import com.fitsync.training.contracts.WorkoutSummary;
import com.fitsync.training.contracts.Workouts;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Training's public {@link Workouts} contract over the session repository (FR-18). */
@Component
class WorkoutsAdapter implements Workouts {

    private final WorkoutSessionRepository sessions;

    WorkoutsAdapter(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public List<WorkoutSummary> completedSince(UUID clientId, Instant since) {
        return sessions.findCompletedSince(new ClientId(clientId), since).stream()
                .map(WorkoutsAdapter::summary)
                .toList();
    }

    private static WorkoutSummary summary(WorkoutSession session) {
        return new WorkoutSummary(session.id().value(), session.startedAt(), session.completedAt().orElseThrow(),
                session.exercises().size(), session.workingSetCount(), session.workingVolumeKg());
    }
}
