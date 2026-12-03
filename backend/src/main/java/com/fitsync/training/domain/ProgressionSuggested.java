package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain event: the engine proposed a target for the client's next workout on an exercise (FR-09; specification,
 * section 7, the flow). Notification will tell the client and the coach (FR-24); like {@link WorkoutCompleted}, it
 * gets a public {@code training.contracts} copy when that module is built (week 7).
 */
public record ProgressionSuggested(ProgressionSuggestionId suggestionId, ClientId clientId, ExerciseId exerciseId,
                                   NextTarget target, Instant occurredOn) implements DomainEvent {

    public ProgressionSuggested {
        Objects.requireNonNull(suggestionId, "suggestionId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        Objects.requireNonNull(target, "target must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
