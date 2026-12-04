package com.fitsync.training.infrastructure;

import com.fitsync.training.contracts.WorkoutOwners;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Training's public {@link WorkoutOwners} contract over the session repository. */
@Component
class WorkoutOwnersAdapter implements WorkoutOwners {

    private final WorkoutSessionRepository sessions;

    WorkoutOwnersAdapter(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Optional<UUID> ownerOfCompleted(UUID workoutId) {
        return sessions.findById(new WorkoutSessionId(workoutId))
                .filter(WorkoutSession::isCompleted)
                .map(session -> session.clientId().value());
    }
}
