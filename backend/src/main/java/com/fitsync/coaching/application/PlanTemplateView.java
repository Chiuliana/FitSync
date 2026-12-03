package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.PlanDay;
import com.fitsync.coaching.domain.PlanExercise;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanWeek;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * A plan template as the API shows it (FR-16). The ids of the weeks, days and exercises are included: a client's
 * copy is personalised by them (FR-17).
 */
public record PlanTemplateView(UUID id, String name, Instant createdAt, List<WeekView> weeks) {

    public record WeekView(UUID id, int number, List<DayView> days) {
    }

    public record DayView(UUID id, String name, List<ExerciseView> exercises) {
    }

    public record ExerciseView(UUID id, UUID exerciseId, int sets, int minReps, int maxReps) {
    }

    public static PlanTemplateView of(PlanTemplate template) {
        var weeks = template.weeks();
        return new PlanTemplateView(template.id().value(), template.name(), template.createdAt(),
                IntStream.range(0, weeks.size()).mapToObj(index -> week(weeks.get(index), index + 1)).toList());
    }

    private static WeekView week(PlanWeek week, int number) {
        return new WeekView(week.id().value(), number, week.days().stream().map(PlanTemplateView::day).toList());
    }

    private static DayView day(PlanDay day) {
        return new DayView(day.id().value(), day.name(),
                day.exercises().stream().map(PlanTemplateView::exercise).toList());
    }

    private static ExerciseView exercise(PlanExercise exercise) {
        var prescription = exercise.prescription();
        return new ExerciseView(exercise.id().value(), exercise.exerciseId().value(), prescription.sets(),
                prescription.minReps(), prescription.maxReps());
    }
}
