package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Domain event: a client completed a workout (FR-05; specification, section 7). It is the start of the progression
 * flow: {@code CompleteWorkoutCommand} → {@code WorkoutCompleted} → observers.
 * <p>
 * <b>Observer pattern (pattern 11).</b> The session records this event and the application layer hands it to the
 * {@code DomainEventDispatcher} (the subject). Whoever cares registers a {@code DomainEventHandler} (an observer):
 * personal records (FR-08) and the progression engine (FR-09) inside Training. The session does not know any of
 * them, so a new reaction never changes this module's code.
 * <p>
 * It lives in the domain because the domain records it, and the domain may import only {@code sharedkernel}
 * (specification, section 6, rule 1). When another module needs it (Social challenges, week 6), an adapter in
 * Training's {@code infrastructure} will publish a {@code training.contracts} copy of it (ADR 0004), so other modules
 * never see the domain.
 * <p>
 * The event carries ids, not the sets: an observer that needs more loads it through its own port, so the event stays
 * small and does not freeze the shape of the session into the contract.
 *
 * @param exercises the catalogue exercises with at least one working set, in the order they were done, without
 *                  repeats; warm-up-only exercises are left out, because progression and records ignore warm-ups
 * @param occurredOn when the workout was completed
 */
public record WorkoutCompleted(WorkoutSessionId sessionId, ClientId clientId, List<ExerciseId> exercises,
                               Instant occurredOn) implements DomainEvent {

    public WorkoutCompleted {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
        exercises = List.copyOf(exercises);
    }
}
