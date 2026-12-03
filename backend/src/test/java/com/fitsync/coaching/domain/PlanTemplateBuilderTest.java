package com.fitsync.coaching.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.tuple;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** FR-16: a coach's plan template, built with the Builder pattern (pattern 1, its second use). */
class PlanTemplateBuilderTest {

    private static final CoachId MARIA = new CoachId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId DEADLIFT = new ExerciseId(UUID.randomUUID());

    @Test
    void theCallsReadLikeThePlanAndBuildTheWholeTree() {
        var template = PlanTemplate.builder(MARIA, "  Beginner full body  ", NOW)
                .week()
                    .day("Full body A")
                        .exercise(SQUAT, Prescription.of(3, 5))
                        .exercise(BENCH, Prescription.of(3, 8, 12))
                    .day("Full body B")
                        .exercise(DEADLIFT, Prescription.of(1, 5))
                .week()
                    .day("Full body A")
                        .exercise(SQUAT, Prescription.of(4, 5))
                .build().orElseThrow();

        assertThat(template.name()).isEqualTo("Beginner full body");
        assertThat(template.isOwnedBy(MARIA)).isTrue();
        assertThat(template.isOwnedBy(new CoachId(UUID.randomUUID()))).isFalse();
        assertThat(template.createdAt()).isEqualTo(NOW);
        assertThat(template.weeks()).hasSize(2);
        var firstWeek = template.weeks().getFirst();
        assertThat(firstWeek.days()).extracting(PlanDay::name).containsExactly("Full body A", "Full body B");
        assertThat(firstWeek.days().getFirst().exercises())
                .extracting(PlanExercise::exerciseId, PlanExercise::prescription)
                .containsExactly(tuple(SQUAT, Prescription.of(3, 5)),
                        tuple(BENCH, Prescription.of(3, 8, 12)));
        assertThat(template.weeks().getLast().days().getFirst().exercises().getFirst().prescription())
                .isEqualTo(Prescription.of(4, 5));                                // week 2: one more set
        assertThat(template.exerciseIds()).containsExactly(SQUAT, BENCH, DEADLIFT);  // once each, in order
    }

    @Test
    void aLoadedTemplateKeepsEveryId() {
        var templateId = PlanTemplateId.newId();
        var weekId = PlanWeekId.newId();
        var dayId = PlanDayId.newId();
        var exerciseId = PlanExerciseId.newId();

        var template = PlanTemplate.builder(MARIA, "Loaded", NOW).id(templateId)
                .week(weekId).day(dayId, "Push").exercise(exerciseId, BENCH, Prescription.of(3, 8))
                .build().orElseThrow();

        assertThat(template.id()).isEqualTo(templateId);
        assertThat(template.weeks().getFirst().id()).isEqualTo(weekId);
        assertThat(template.weeks().getFirst().days().getFirst().id()).isEqualTo(dayId);
        assertThat(template.weeks().getFirst().days().getFirst().exercises().getFirst().id()).isEqualTo(exerciseId);
    }

    @Test
    void theWholeTreeIsCheckedAndTheCoachIsToldWhatIsWrong() {
        assertRefused(builder -> builder, CoachingErrors.WEEKS_INVALID);                        // no weeks
        assertRefused(PlanTemplateBuilder::week, CoachingErrors.DAYS_INVALID);                 // a week without days
        assertRefused(builder -> builder.week().day("  "), CoachingErrors.DAYS_INVALID);       // a nameless day
        assertRefused(builder -> builder.week().day("x".repeat(PlanDay.MAX_NAME_LENGTH + 1))
                .exercise(SQUAT, Prescription.of(3, 5)), CoachingErrors.DAYS_INVALID);
        assertRefused(builder -> builder.week().day("Push"), CoachingErrors.EXERCISES_INVALID); // an empty day
        assertRefused(builder -> {
            builder.week();
            for (int day = 0; day <= PlanWeek.MAX_DAYS; day++) {
                builder.day("Day " + day).exercise(SQUAT, Prescription.of(3, 5));
            }
            return builder;
        }, CoachingErrors.DAYS_INVALID);
        assertRefused(builder -> {
            builder.week().day("Long day");
            for (int exercise = 0; exercise <= PlanDay.MAX_EXERCISES; exercise++) {
                builder.exercise(SQUAT, Prescription.of(1, 5));
            }
            return builder;
        }, CoachingErrors.EXERCISES_INVALID);
        assertRefused(builder -> {
            for (int week = 0; week <= PlanTemplate.MAX_WEEKS; week++) {
                builder.week().day("Full body").exercise(SQUAT, Prescription.of(3, 5));
            }
            return builder;
        }, CoachingErrors.WEEKS_INVALID);
    }

    @Test
    void aTemplateNeedsAName() {
        for (var name : new String[] {null, "   ", "x".repeat(PlanTemplate.MAX_NAME_LENGTH + 1)}) {
            assertThat(oneDay(PlanTemplate.builder(MARIA, name, NOW)).build())
                    .isEqualTo(Result.failure(CoachingErrors.TEMPLATE_NAME_INVALID));
        }
    }

    @Test
    void partsInTheWrongOrderAreAProgrammingErrorAndABuilderBuildsOnce() {
        assertThatIllegalStateException().isThrownBy(() -> PlanTemplate.builder(MARIA, "x", NOW).day("Push"));
        assertThatIllegalStateException().isThrownBy(() -> PlanTemplate.builder(MARIA, "x", NOW).week()
                .exercise(SQUAT, Prescription.of(3, 5)));

        var builder = oneDay(PlanTemplate.builder(MARIA, "Once", NOW));
        builder.build();
        assertThatIllegalStateException().isThrownBy(builder::build);
    }

    @Test
    void aPrescriptionIsSetsAndARepRange() {
        assertThat(Prescription.parse(3, 5, null)).isEqualTo(Result.success(Prescription.of(3, 5)));
        assertThat(Prescription.parse(3, 8, 12)).isEqualTo(Result.success(new Prescription(3, 8, 12)));
        for (var invalid : new Integer[][] {{null, 5, 5}, {3, null, 5}, {0, 5, 5}, {11, 5, 5}, {3, 0, 5},
                {3, 12, 8}, {3, 5, 51}}) {
            assertThat(Prescription.parse(invalid[0], invalid[1], invalid[2]))
                    .isEqualTo(Result.failure(CoachingErrors.PRESCRIPTION_INVALID));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> Prescription.of(3, 12, 8));
    }

    private static PlanTemplateBuilder oneDay(PlanTemplateBuilder builder) {
        return builder.week().day("Full body").exercise(SQUAT, Prescription.of(3, 5));
    }

    private static void assertRefused(UnaryOperator<PlanTemplateBuilder> parts, DomainError error) {
        assertThat(parts.apply(PlanTemplate.builder(MARIA, "Plan", NOW)).build()).isEqualTo(Result.failure(error));
    }
}
