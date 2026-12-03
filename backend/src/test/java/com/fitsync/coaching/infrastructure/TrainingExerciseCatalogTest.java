package com.fitsync.coaching.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.training.contracts.ExerciseSummary;
import com.fitsync.training.contracts.Exercises;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-16: Coaching checks a template's exercises only through Training's contract. */
class TrainingExerciseCatalogTest {

    private static final UUID SQUAT = UUID.randomUUID();

    private final Exercises training = ids -> ids.stream().filter(SQUAT::equals)
            .map(id -> new ExerciseSummary(id, "Back squat", "COMPOUND")).toList();
    private final TrainingExerciseCatalog catalog = new TrainingExerciseCatalog(training);

    @Test
    void namesTheExercisesTrainingDoesNotKnow() {
        var unknown = new ExerciseId(UUID.randomUUID());

        assertThat(catalog.unknownAmong(Set.of(new ExerciseId(SQUAT), unknown))).containsExactly(unknown);
        assertThat(catalog.unknownAmong(Set.of(new ExerciseId(SQUAT)))).isEmpty();
    }
}
