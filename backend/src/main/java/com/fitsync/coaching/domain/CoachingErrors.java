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

    public static final DomainError ALREADY_LINKED =
            new DomainError("coaching.link.exists",
                    "This client already has an invitation from you or is already your client");

    public static final DomainError INVITATION_NOT_FOUND =
            new DomainError("coaching.link.not-found", "No such invitation");

    public static final DomainError INVITATION_ANSWERED =
            new DomainError("coaching.link.answered", "This invitation has already been answered");

    public static final DomainError CLIENT_HAS_COACH =
            new DomainError("coaching.link.client-has-coach",
                    "A client has one coach at a time: you already have a coach");

    private CoachingErrors() {
    }
}
