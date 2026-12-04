package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.WorkoutOwnership;
import com.fitsync.training.contracts.WorkoutOwners;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements {@link WorkoutOwnership} with Training's public {@code WorkoutOwners} contract. */
@Component
class TrainingWorkoutOwnership implements WorkoutOwnership {

    private final WorkoutOwners owners;

    TrainingWorkoutOwnership(WorkoutOwners owners) {
        this.owners = owners;
    }

    @Override
    public Optional<ClientId> ownerOfCompleted(UUID workoutId) {
        return owners.ownerOfCompleted(workoutId).map(ClientId::new);
    }
}
