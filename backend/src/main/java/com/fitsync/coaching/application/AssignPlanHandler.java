package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.PlanAssignment;
import com.fitsync.coaching.domain.PlanAssignmentId;
import com.fitsync.coaching.domain.PlanAssignmentRepository;
import com.fitsync.coaching.domain.PlanExerciseId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateId;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.Prescription;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Assigns a plan to a client (FR-17): the coach's template is copied (Prototype, pattern 2), the copy is
 * personalised, and the client's previous plan, if any, is replaced. Only one of the coach's clients (an accepted
 * invitation) can be given a plan. {@code PlanAssigned} goes to the event dispatcher. The first problem is returned
 * and nothing is saved.
 */
public final class AssignPlanHandler implements CommandHandler<AssignPlanCommand, Result<PlanAssignmentView>> {

    private final PlanTemplateRepository templates;
    private final PlanAssignmentRepository assignments;
    private final CoachClientRepository links;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public AssignPlanHandler(PlanTemplateRepository templates, PlanAssignmentRepository assignments,
                             CoachClientRepository links, DomainEventDispatcher events, Clock clock) {
        this.templates = templates;
        this.assignments = assignments;
        this.links = links;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<AssignPlanCommand> commandType() {
        return AssignPlanCommand.class;
    }

    @Override
    public Result<PlanAssignmentView> handle(AssignPlanCommand command) {
        var coach = new CoachId(command.coachId());
        var template = templates.findById(new PlanTemplateId(command.templateId()))
                .filter(found -> found.isOwnedBy(coach) && !found.isCopy());
        if (template.isEmpty()) {
            return Result.failure(CoachingErrors.TEMPLATE_NOT_FOUND);
        }
        if (command.clientId() == null || links.findLive(coach, new ClientId(command.clientId()))
                .filter(CoachClient::isActive).isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_LINKED);
        }
        var client = new ClientId(command.clientId());
        var copy = template.get().deepCopy();
        var personalised = personalise(template.get(), copy, command.changes());
        if (personalised instanceof Result.Failure<PlanTemplate>(var error)) {
            return Result.failure(error);
        }
        var today = LocalDate.now(clock);
        var startDate = command.startDate() == null ? today : command.startDate();
        return PlanAssignment.assign(PlanAssignmentId.newId(), coach, client, copy, startDate, today, clock.instant())
                .map(assignment -> {
                    assignments.findActiveByClient(client).ifPresent(previous -> {
                        previous.replace();
                        assignments.save(previous);
                    });
                    templates.add(copy);
                    assignments.save(assignment);
                    events.dispatchAll(assignment.pullDomainEvents());
                    return PlanAssignmentView.of(assignment, copy);
                });
    }

    /** Applies each change to the copy, at the place its exercise has in the template. */
    private static Result<PlanTemplate> personalise(PlanTemplate template, PlanTemplate copy,
                                                    List<AssignPlanCommand.Change> changes) {
        for (var change : changes == null ? List.<AssignPlanCommand.Change>of() : changes) {
            if (change == null || change.planExerciseId() == null) {
                return Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
            }
            var position = template.positionOf(new PlanExerciseId(change.planExerciseId()));
            if (position.isEmpty()) {
                return Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
            }
            var changed = Prescription.parse(change.sets(), change.minReps(), change.maxReps())
                    .flatMap(prescription -> copy.prescribe(position.get(), prescription));
            if (changed instanceof Result.Failure<PlanTemplate>(var error)) {
                return Result.failure(error);
            }
        }
        return Result.success(copy);
    }
}
