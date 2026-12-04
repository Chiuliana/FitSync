package com.fitsync.reporting.domain;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * <b>Template Method – the Abstract Class</b> (pattern 15, FR-27). Every report is made the same way: check who may
 * see it, choose the period, read the client's data from three modules, split it into rows, add it up, and explain
 * it. {@link #generate(ReportRequest)} is that skeleton, and it is {@code final}, so no report can skip a step or do
 * them in another order (no report is shown before the access check, none reads data twice). The steps that differ
 * are left to subclasses:
 * <ul>
 *   <li>primitive operations (must be written): {@link #kind()}, {@link #period(LocalDate)},
 *       {@link #rows(Period)}, {@link #rowLabel(Period)}, {@link #title(Period)};</li>
 *   <li>hooks (have a default, may be changed): {@link #checkAccess(ReportRequest)} — only the client themselves —
 *       and {@link #notes(ClientHistory)} — none.</li>
 * </ul>
 * Concrete classes: {@link WeeklyReport}, {@link MonthlyReport}, {@link CoachClientReport}.
 */
public abstract class ReportGenerator {

    private final WorkoutLog workouts;
    private final WeightLog weights;
    private final NutritionLog nutrition;

    protected ReportGenerator(WorkoutLog workouts, WeightLog weights, NutritionLog nutrition) {
        this.workouts = Objects.requireNonNull(workouts, "workouts must not be null");
        this.weights = Objects.requireNonNull(weights, "weights must not be null");
        this.nutrition = Objects.requireNonNull(nutrition, "nutrition must not be null");
    }

    /** The template method: the same steps, in the same order, for every report. */
    public final Result<Report> generate(ReportRequest request) {
        Optional<DomainError> refused = checkAccess(request);                         // 1. hook
        if (refused.isPresent()) {
            return Result.failure(refused.get());
        }
        Period period = period(request.date());                                       // 2. primitive
        ClientHistory history = read(request.client(), period);                       // 3. fixed
        List<ReportRow> rows = rows(period).stream()                                  // 4. primitive (how to split)
                .map(part -> history.within(part).row(rowLabel(part)))                 //    + fixed (the sums)
                .toList();
        return Result.success(new Report(kind(), title(period), request.client(), period,
                history.summary(),                                                    // 5. fixed
                rows, notes(history)));                                               // 6. hook
    }

    /** Step 3, the same for every report: one read per module for the whole period. */
    private ClientHistory read(UserId client, Period period) {
        return new ClientHistory(period, workouts.completedIn(client, period), weights.weighInsIn(client, period),
                period.days().stream().map(day -> nutrition.day(client, day)).toList());
    }

    /** WEEKLY, MONTHLY or COACH_CLIENT. */
    protected abstract String kind();

    /** The days the report is about, found from any one of them. */
    protected abstract Period period(LocalDate date);

    /** How the period is split into rows. */
    protected abstract List<Period> rows(Period period);

    /** The label of one row. */
    protected abstract String rowLabel(Period row);

    protected abstract String title(Period period);

    /**
     * Hook: whether the viewer may see this client's report; an error to refuse. By default only the client
     * themselves, so a client cannot read another client's report by changing the id (NFR-02).
     */
    protected Optional<DomainError> checkAccess(ReportRequest request) {
        return request.viewer().equals(request.client())
                ? Optional.empty() : Optional.of(ReportingErrors.CLIENT_NOT_FOUND);
    }

    /** Hook: short sentences that explain the numbers; none by default. */
    protected List<String> notes(ClientHistory history) {
        return List.of();
    }
}
