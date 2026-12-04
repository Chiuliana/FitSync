package com.fitsync.social.application;

import com.fitsync.social.domain.ProgressPart;
import com.fitsync.social.domain.WeightProgress;
import com.fitsync.social.domain.WorkoutProgress;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A client's progress as one viewer may see it (FR-20). Each part says whether it is {@code visible}; a hidden part
 * carries no data at all.
 */
public record UserProgressView(UUID userId, WeightPart weight, WorkoutsPart workouts) {

    /** {@code latest} is null when the part is hidden or the client never weighed in. */
    public record WeightPart(boolean visible, Weight latest) {
    }

    public record Weight(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {
    }

    /** {@code recent} is empty when the part is hidden. */
    public record WorkoutsPart(boolean visible, List<Workout> recent) {
    }

    /** @param personalRecords exercises with a record set in this workout that still stands (FR-21) */
    public record Workout(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg,
                          int personalRecords) {

        public Workout(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg) {
            this(id, completedAt, exercises, workingSets, volumeKg, 0);
        }
    }

    static UserProgressView of(UUID userId, ProgressPart<Optional<WeightProgress>> weight,
                               ProgressPart<List<WorkoutProgress>> workouts) {
        return new UserProgressView(userId, weightPart(weight), workoutsPart(workouts));
    }

    private static WeightPart weightPart(ProgressPart<Optional<WeightProgress>> part) {
        return switch (part) {
            case ProgressPart.Visible<Optional<WeightProgress>>(var latest) -> new WeightPart(true,
                    latest.map(w -> new Weight(w.date(), w.kg(), w.average7dKg())).orElse(null));
            case ProgressPart.Hidden<Optional<WeightProgress>>() -> new WeightPart(false, null);
        };
    }

    private static WorkoutsPart workoutsPart(ProgressPart<List<WorkoutProgress>> part) {
        return switch (part) {
            case ProgressPart.Visible<List<WorkoutProgress>>(var recent) -> new WorkoutsPart(true, recent.stream()
                    .map(w -> new Workout(w.id(), w.completedAt(), w.exercises(), w.workingSets(), w.volumeKg(),
                            w.personalRecords()))
                    .toList());
            case ProgressPart.Hidden<List<WorkoutProgress>>() -> new WorkoutsPart(false, List.of());
        };
    }
}
