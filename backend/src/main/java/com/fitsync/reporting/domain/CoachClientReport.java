package com.fitsync.reporting.domain;

import com.fitsync.sharedkernel.DomainError;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * <b>Template Method – a Concrete Class.</b> The report a coach reads about one of their clients, for a week or a
 * month (FR-27). It changes both hooks: only the client's <b>active coach</b> may see it, and its notes are about
 * <b>adherence</b>, what a coach acts on: how often the client trains, how many days they logged food, and how many of
 * those were on target.
 * <p>
 * It shows the client's data whatever their privacy settings: accepting a coach means sharing with them (decided in
 * week 6).
 */
public final class CoachClientReport extends ReportGenerator {

    private final ReportPeriod length;
    private final CoachRelation coaching;

    public CoachClientReport(ReportPeriod length, CoachRelation coaching, WorkoutLog workouts, WeightLog weights,
                             NutritionLog nutrition) {
        super(workouts, weights, nutrition);
        this.length = Objects.requireNonNull(length, "length must not be null");
        this.coaching = Objects.requireNonNull(coaching, "coaching must not be null");
    }

    @Override
    protected String kind() {
        return "COACH_CLIENT";
    }

    @Override
    protected Period period(LocalDate date) {
        return length.around(date);
    }

    @Override
    protected List<Period> rows(Period period) {
        return length.rows(period);
    }

    @Override
    protected String rowLabel(Period row) {
        return length == ReportPeriod.WEEK ? ReportText.dayOfWeek(row.from()) : ReportText.range(row);
    }

    @Override
    protected String title(Period period) {
        return "Client report: " + ReportText.range(period);
    }

    /** Only the client's active coach; anybody else is told the client is not found (NFR-02). */
    @Override
    protected Optional<DomainError> checkAccess(ReportRequest request) {
        return coaching.isActiveCoachOf(request.viewer(), request.client())
                ? Optional.empty() : Optional.of(ReportingErrors.CLIENT_NOT_FOUND);
    }

    @Override
    protected List<String> notes(ClientHistory history) {
        int days = history.period().days().size();
        var perWeek = BigDecimal.valueOf(history.workouts().size() * 7L)
                .divide(BigDecimal.valueOf(days), 1, RoundingMode.HALF_UP);
        List<String> notes = new ArrayList<>();
        notes.add("Training: " + ReportText.count(history.workouts().size(), "workout") + ", "
                + perWeek.stripTrailingZeros().toPlainString() + " a week on average.");
        notes.add("Food logging: " + history.daysWithFood() + " of " + days + " days; on the calorie target (±10%) on "
                + history.daysOnCalorieTarget() + " of them.");
        if (history.weightChangeKg() != null) {
            notes.add("Weight trend: " + ReportText.signedKg(history.weightChangeKg()) + " (7-day average).");
        } else {
            notes.add("Weight trend: not enough weigh-ins.");
        }
        return notes;
    }
}
