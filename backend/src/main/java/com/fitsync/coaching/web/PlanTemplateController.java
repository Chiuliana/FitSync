package com.fitsync.coaching.web;

import com.fitsync.coaching.application.AssignPlanCommand;
import com.fitsync.coaching.application.CreatePlanTemplateCommand;
import com.fitsync.coaching.application.GetPlanTemplateHandler;
import com.fitsync.coaching.application.GetPlanTemplateQuery;
import com.fitsync.coaching.application.PlanAssignmentView;
import com.fitsync.coaching.application.PlanTemplateSummary;
import com.fitsync.coaching.application.PlanTemplateView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A coach's plan templates (FR-16; specification, section 10: {@code POST /coach/templates}), for coaches only. The
 * coach is the {@code sub} of the verified token (NFR-02).
 */
@RestController
@RequestMapping("/api/v1/coach/templates")
@PreAuthorize("hasRole('COACH')")
class PlanTemplateController {

    record CreatePlanTemplateRequest(String name, List<WeekRequest> weeks) {
    }

    record WeekRequest(List<DayRequest> days) {
    }

    record DayRequest(String name, List<ExerciseRequest> exercises) {
    }

    /** {@code maxReps} left out means fixed reps. */
    record ExerciseRequest(UUID exerciseId, Integer sets, Integer minReps, Integer maxReps) {
    }

    /** {@code startDate} left out means today; {@code changes} personalise exercises named by their template id. */
    record AssignRequest(UUID clientId, LocalDate startDate, List<ChangeRequest> changes) {
    }

    record ChangeRequest(UUID planExerciseId, Integer sets, Integer minReps, Integer maxReps) {
    }

    private final CommandDispatcher commands;
    private final GetPlanTemplateHandler getTemplate;

    PlanTemplateController(CommandDispatcher commands, GetPlanTemplateHandler getTemplate) {
        this.commands = commands;
        this.getTemplate = getTemplate;
    }

    /** {@code POST /api/v1/coach/templates}: creates a template, the whole tree at once. */
    @PostMapping
    ResponseEntity<?> create(@AuthenticationPrincipal Jwt token, @RequestBody CreatePlanTemplateRequest request) {
        var command = new CreatePlanTemplateCommand(coachId(token), request.name(),
                request.weeks() == null ? null : request.weeks().stream().map(PlanTemplateController::week).toList());
        return switch (commands.dispatch(command)) {
            case Result.Success<PlanTemplateView>(PlanTemplateView template) ->
                    ResponseEntity.created(URI.create("/api/v1/coach/templates/" + template.id())).body(template);
            case Result.Failure<PlanTemplateView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/coach/templates}: the coach's templates, by name. */
    @GetMapping
    List<PlanTemplateSummary> list(@AuthenticationPrincipal Jwt token) {
        return getTemplate.list(coachId(token));
    }

    /** {@code GET /api/v1/coach/templates/{id}}: one of the coach's templates; another coach's is "not found". */
    @GetMapping("/{id}")
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return switch (getTemplate.handle(new GetPlanTemplateQuery(coachId(token), id))) {
            case Result.Success<PlanTemplateView>(PlanTemplateView template) -> ResponseEntity.ok(template);
            case Result.Failure<PlanTemplateView>(DomainError error) ->
                    CoachingProblems.toResponse(error, HttpStatus.NOT_FOUND);
        };
    }

    /**
     * {@code POST /api/v1/coach/templates/{id}/assign}: gives one of the coach's clients a personalised copy of the
     * template (FR-17; Prototype, pattern 2). Replaces the client's previous plan.
     */
    @PostMapping("/{id}/assign")
    ResponseEntity<?> assign(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @RequestBody AssignRequest request) {
        var changes = request.changes() == null ? null : request.changes().stream()
                .map(change -> change == null ? null : new AssignPlanCommand.Change(change.planExerciseId(),
                        change.sets(), change.minReps(), change.maxReps()))
                .toList();
        var command = new AssignPlanCommand(coachId(token), id, request.clientId(), request.startDate(), changes);
        return switch (commands.dispatch(command)) {
            case Result.Success<PlanAssignmentView>(PlanAssignmentView assignment) ->
                    ResponseEntity.status(HttpStatus.CREATED).body(assignment);
            case Result.Failure<PlanAssignmentView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    private static CreatePlanTemplateCommand.Week week(WeekRequest week) {
        return week == null ? null : new CreatePlanTemplateCommand.Week(week.days() == null ? null
                : week.days().stream().map(PlanTemplateController::day).toList());
    }

    private static CreatePlanTemplateCommand.Day day(DayRequest day) {
        return day == null ? null : new CreatePlanTemplateCommand.Day(day.name(), day.exercises() == null ? null
                : day.exercises().stream().map(exercise -> exercise == null ? null
                        : new CreatePlanTemplateCommand.Exercise(exercise.exerciseId(), exercise.sets(),
                                exercise.minReps(), exercise.maxReps())).toList());
    }

    private static UUID coachId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
