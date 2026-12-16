package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.DomainError;

/** The Coaching module's business errors, with stable codes for the API (RFC 9457 Problem Details). */
public final class CoachingErrors {

    public static final DomainError TEMPLATE_NAME_INVALID =
            new DomainError("coaching.template.name-invalid",
                    "A template needs a name of at most " + PlanTemplate.MAX_NAME_LENGTH + " characters");

    public static final DomainError WEEKS_INVALID =
            new DomainError("coaching.template.weeks-invalid",
                    "A template has 1 to " + PlanTemplate.MAX_WEEKS + " weeks");

    public static final DomainError DAYS_INVALID =
            new DomainError("coaching.template.days-invalid",
                    "Each week has 1 to " + PlanWeek.MAX_DAYS + " training days, each with a name of at most "
                            + PlanDay.MAX_NAME_LENGTH + " characters");

    public static final DomainError EXERCISES_INVALID =
            new DomainError("coaching.template.exercises-invalid",
                    "Each training day has 1 to " + PlanDay.MAX_EXERCISES + " exercises");

    public static final DomainError PRESCRIPTION_INVALID =
            new DomainError("coaching.template.prescription-invalid",
                    "An exercise has 1 to " + Prescription.MAX_SETS + " sets of 1 to " + Prescription.MAX_REPS
                            + " reps, and the lowest reps are not above the highest");

    public static final DomainError EXERCISE_UNKNOWN =
            new DomainError("coaching.template.exercise-unknown",
                    "Every exercise of a template must be one of the catalogue's exercises");

    public static final DomainError TEMPLATE_NOT_FOUND =
            new DomainError("coaching.template.not-found", "No such plan template");

    public static final DomainError CLIENT_NOT_FOUND =
            new DomainError("coaching.client.not-found", "No client is registered with this email");

    public static final DomainError CLIENT_NOT_COACHED =
            new DomainError("coaching.client.not-coached", "This person is not one of your clients");

    public static final DomainError ALREADY_LINKED =
            new DomainError("coaching.link.exists",
                    "This client already has an invitation from you or is already your client");

    public static final DomainError INVITATION_NOT_FOUND =
            new DomainError("coaching.link.not-found", "No such invitation");

    public static final DomainError INVITATION_ANSWERED =
            new DomainError("coaching.link.answered", "This invitation has already been answered");

    public static final DomainError LINK_NOT_FOUND =
            new DomainError("coaching.link.not-found", "No such coaching link");

    public static final DomainError LINK_NOT_ACTIVE =
            new DomainError("coaching.link.not-active", "Only an active coaching link can be ended");

    public static final DomainError CLIENT_HAS_COACH =
            new DomainError("coaching.link.client-has-coach",
                    "A client has one coach at a time: you already have a coach");

    public static final DomainError PLAN_EXERCISE_NOT_FOUND =
            new DomainError("coaching.assignment.exercise-not-found",
                    "A personalised exercise must be one of the template's exercises");

    public static final DomainError CLIENT_NOT_LINKED =
            new DomainError("coaching.assignment.client-not-linked",
                    "A plan can be assigned only to one of your clients (an accepted invitation)");

    public static final DomainError START_DATE_INVALID =
            new DomainError("coaching.assignment.start-date-invalid",
                    "The plan starts at most one day before today and at most "
                            + PlanAssignment.MAX_DAYS_AHEAD + " days after today");

    public static final DomainError PLAN_NOT_ASSIGNED =
            new DomainError("coaching.assignment.not-found", "No plan is assigned to you yet");

    public static final DomainError COMMENT_INVALID =
            new DomainError("coaching.comment.invalid",
                    "A comment must have 1 to " + SessionComment.MAX_LENGTH + " characters");

    public static final DomainError WORKOUT_NOT_FOUND =
            new DomainError("coaching.workout.not-found", "This client has no such completed workout");

    private CoachingErrors() {
    }
}
