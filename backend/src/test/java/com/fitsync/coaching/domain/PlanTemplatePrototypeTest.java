package com.fitsync.coaching.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-17: each client gets a deep copy of the template (Prototype, pattern 2), which can be personalised alone. */
class PlanTemplatePrototypeTest {

    private static final CoachId MARIA = new CoachId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());

    private final PlanTemplate template = PlanTemplate.builder(MARIA, "Beginner full body", NOW)
            .week()
                .day("Full body A").exercise(SQUAT, Prescription.of(3, 5)).exercise(BENCH, Prescription.of(3, 8, 12))
                .day("Full body B").exercise(SQUAT, Prescription.of(3, 5))
            .week()
                .day("Full body A").exercise(SQUAT, Prescription.of(4, 5))
            .build().orElseThrow();

    @Test
    void theCopyIsTheSamePlanWithNewIdsEverywhere() {
        var copy = template.deepCopy();

        assertThat(copy.name()).isEqualTo(template.name());
        assertThat(copy.ownerId()).isEqualTo(MARIA);
        assertThat(copy.copiedFrom()).hasValue(template.id());
        assertThat(copy.isCopy()).isTrue();
        assertThat(template.isCopy()).isFalse();
        assertThat(shape(copy)).isEqualTo(shape(template));                 // same weeks, days, exercises, numbers
        Set<Object> ids = new HashSet<>(ids(template));
        ids.retainAll(ids(copy));
        assertThat(ids).isEmpty();                                          // no part is shared
    }

    @Test
    void personalisingACopyChangesNeitherTheTemplateNorAnotherCopy() {
        var anasPlan = template.deepCopy();
        var dansPlan = template.deepCopy();
        var squatOfDayA = template.positionOf(template.weeks().getFirst().days().getFirst().exercises().getFirst().id())
                .orElseThrow();

        assertThat(anasPlan.prescribe(squatOfDayA, Prescription.of(4, 3))).isEqualTo(Result.success(anasPlan));

        assertThat(firstExercise(anasPlan).prescription()).isEqualTo(Prescription.of(4, 3));
        assertThat(firstExercise(template).prescription()).isEqualTo(Prescription.of(3, 5));
        assertThat(firstExercise(dansPlan).prescription()).isEqualTo(Prescription.of(3, 5));
    }

    @Test
    void anExerciseIsFoundByItsPlaceInTheTree() {
        var bench = template.weeks().getFirst().days().getFirst().exercises().getLast();
        var weekTwoSquat = template.weeks().getLast().days().getFirst().exercises().getFirst();

        assertThat(template.positionOf(bench.id())).hasValue(new PlanTemplate.Position(0, 0, 1));
        assertThat(template.positionOf(weekTwoSquat.id())).hasValue(new PlanTemplate.Position(1, 0, 0));
        assertThat(template.positionOf(PlanExerciseId.newId())).isEmpty();
    }

    @Test
    void aPlaceOutsideThePlanIsRefused() {
        for (var outside : new PlanTemplate.Position[] {new PlanTemplate.Position(2, 0, 0),
                new PlanTemplate.Position(-1, 0, 0), new PlanTemplate.Position(0, 2, 0),
                new PlanTemplate.Position(0, -1, 0), new PlanTemplate.Position(0, 0, 2),
                new PlanTemplate.Position(0, 0, -1)}) {
            assertThat(template.deepCopy().prescribe(outside, Prescription.of(3, 5)))
                    .isEqualTo(Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND));
        }
    }

    private static PlanExercise firstExercise(PlanTemplate plan) {
        return plan.weeks().getFirst().days().getFirst().exercises().getFirst();
    }

    private static String shape(PlanTemplate plan) {
        var text = new StringBuilder();
        plan.weeks().forEach(week -> {
            text.append("|week");
            week.days().forEach(day -> {
                text.append("|").append(day.name());
                day.exercises().forEach(exercise -> text.append(",").append(exercise.exerciseId())
                        .append(exercise.prescription()));
            });
        });
        return text.toString();
    }

    private static Set<Object> ids(PlanTemplate plan) {
        Set<Object> ids = new HashSet<>();
        ids.add(plan.id());
        plan.weeks().forEach(week -> {
            ids.add(week.id());
            week.days().forEach(day -> {
                ids.add(day.id());
                day.exercises().forEach(exercise -> ids.add(exercise.id()));
            });
        });
        return ids;
    }
}
