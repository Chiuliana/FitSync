package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * What the client should do next time on one exercise, as proposed after a completed workout (FR-09; specification,
 * section 9, {@code ProgressionSuggestion}). The engine computes a {@link NextTarget}, a plain value; this aggregate
 * keeps it with the client, the exercise, the workout it was computed from, and a {@link SuggestionStatus}, so it can
 * be shown in the next workout and, from week 5, approved, modified or blocked by the coach (FR-18).
 * <p>
 * Each completed workout makes a new suggestion; the previous one, if nobody used it, is {@link #supersede superseded}.
 * So a client has at most one {@link SuggestionStatus#PROPOSED} suggestion per exercise, and the older ones stay as a
 * record of how the engine decided.
 */
public final class ProgressionSuggestion extends AggregateRoot<ProgressionSuggestionId> {

    private final ClientId clientId;
    private final ExerciseId exerciseId;
    private final NextTarget target;
    private final WorkoutSessionId basedOn;
    private final Instant createdAt;
    private SuggestionStatus status;
    private NextTarget coachTarget;
    private Instant reviewedAt;

    private ProgressionSuggestion(ProgressionSuggestionId id, ClientId clientId, ExerciseId exerciseId,
                                  NextTarget target, WorkoutSessionId basedOn, Instant createdAt,
                                  SuggestionStatus status, NextTarget coachTarget, Instant reviewedAt) {
        super(id);
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.exerciseId = Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        this.target = Objects.requireNonNull(target, "target must not be null");
        this.basedOn = Objects.requireNonNull(basedOn, "basedOn must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (status.isReviewed() != (reviewedAt != null) || (status == SuggestionStatus.MODIFIED) != (coachTarget != null)) {
            throw new IllegalArgumentException("Only a reviewed suggestion has a review time, and only a modified one "
                    + "has the coach's target");
        }
        this.coachTarget = coachTarget;
        this.reviewedAt = reviewedAt;
    }

    /**
     * A new suggestion, {@link SuggestionStatus#PROPOSED}, which records {@link ProgressionSuggested}.
     *
     * @param basedOn the completed workout whose result led to it
     */
    public static ProgressionSuggestion propose(ClientId client, ExerciseId exercise, NextTarget target,
                                                WorkoutSessionId basedOn, Instant at) {
        var suggestion = new ProgressionSuggestion(ProgressionSuggestionId.newId(), client, exercise, target, basedOn,
                at, SuggestionStatus.PROPOSED, null, null);
        suggestion.registerEvent(new ProgressionSuggested(suggestion.id(), client, exercise, target, at));
        return suggestion;
    }

    /** A suggestion loaded from the database. */
    public static ProgressionSuggestion reconstitute(ProgressionSuggestionId id, ClientId client, ExerciseId exercise,
                                                     NextTarget target, WorkoutSessionId basedOn, Instant createdAt,
                                                     SuggestionStatus status) {
        return reconstitute(id, client, exercise, target, basedOn, createdAt, status, null, null);
    }

    /** A stored suggestion with the coach's review: the coach's target (modified only) and when it was reviewed. */
    public static ProgressionSuggestion reconstitute(ProgressionSuggestionId id, ClientId client, ExerciseId exercise,
                                                     NextTarget target, WorkoutSessionId basedOn, Instant createdAt,
                                                     SuggestionStatus status, NextTarget coachTarget,
                                                     Instant reviewedAt) {
        return new ProgressionSuggestion(id, client, exercise, target, basedOn, createdAt, status, coachTarget,
                reviewedAt);
    }

    /** The coach agrees with the engine (FR-18). */
    public Result<ProgressionSuggestion> approve(Instant now) {
        return review(SuggestionStatus.APPROVED, null, now);
    }

    /**
     * The coach sets another weight and reps (FR-18); the engine's reason is kept, so both the engine's and the
     * coach's numbers remain visible.
     */
    public Result<ProgressionSuggestion> modify(Weight weight, Reps reps, Instant now) {
        return review(SuggestionStatus.MODIFIED, new NextTarget(weight, reps, target.reason()), now);
    }

    /** The coach stops the suggestion: the client's next workout is not prefilled (FR-18). */
    public Result<ProgressionSuggestion> block(Instant now) {
        return review(SuggestionStatus.BLOCKED, null, now);
    }

    /** Only a proposed suggestion can be reviewed, once; a superseded one belongs to an older workout. */
    private Result<ProgressionSuggestion> review(SuggestionStatus decision, NextTarget newTarget, Instant now) {
        if (status != SuggestionStatus.PROPOSED) {
            return Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED);
        }
        status = decision;
        coachTarget = newTarget;
        reviewedAt = Objects.requireNonNull(now, "now must not be null");
        return Result.success(this);
    }

    /**
     * What the client should do next time: the coach's target when modified, nothing when blocked, otherwise the
     * engine's target.
     */
    public Optional<NextTarget> targetForClient() {
        return switch (status) {
            case BLOCKED -> Optional.empty();
            case MODIFIED -> Optional.of(coachTarget);
            default -> Optional.of(target);
        };
    }

    /** The coach's target; present only when the coach modified the suggestion. */
    public Optional<NextTarget> coachTarget() {
        return Optional.ofNullable(coachTarget);
    }

    /** When the coach reviewed the suggestion; empty while not reviewed. */
    public Optional<Instant> reviewedAt() {
        return Optional.ofNullable(reviewedAt);
    }

    /**
     * A newer suggestion replaces this one. Only a suggestion still {@link SuggestionStatus#PROPOSED} changes: from
     * week 5, one the coach already decided on keeps that decision.
     *
     * @return whether the status changed, so the caller knows whether to save it
     */
    public boolean supersede() {
        if (status != SuggestionStatus.PROPOSED) {
            return false;
        }
        status = SuggestionStatus.SUPERSEDED;
        return true;
    }

    public ClientId clientId() {
        return clientId;
    }

    public ExerciseId exerciseId() {
        return exerciseId;
    }

    public NextTarget target() {
        return target;
    }

    /** The completed workout the suggestion was computed from. */
    public WorkoutSessionId basedOn() {
        return basedOn;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public SuggestionStatus status() {
        return status;
    }
}
