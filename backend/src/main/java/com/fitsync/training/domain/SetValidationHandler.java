package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.Optional;

/**
 * <b>Chain of Responsibility pattern</b>: one link of the chain that checks a set before it is logged
 * (FR-05; specification, section 8, pattern 14).
 * <p>
 * <b>The problem.</b> A set must pass several rules that depend on the exercise and on the sets already logged
 * (the weight step, whether the exercise needs weight at all, warm-ups lighter than working sets), and more rules
 * will come. Written as one method, they become a long {@code if}/{@code else} block that grows with each rule,
 * where the order is hidden and one rule cannot be tested alone.
 * <p>
 * <b>The solution.</b> Each rule is a small handler that checks one thing. If it finds a problem, it stops the chain
 * and returns the error; otherwise it passes the set to the next handler. Who comes after whom is decided in one
 * place ({@link SetValidationChain}), so a rule is added, removed or moved without touching the others, and the
 * client gets the first, most basic problem.
 * <p>
 * The same shape is used by the progression rules ({@code ProgressionRule}, specification, section 7).
 */
public abstract class SetValidationHandler {

    private SetValidationHandler next;

    /**
     * Links the handler that runs after this one, and returns it, so a chain reads in its order:
     * {@code first.setNext(second).setNext(third)}.
     */
    public SetValidationHandler setNext(SetValidationHandler next) {
        this.next = next;
        return next;
    }

    /** Runs this rule, then (if it passed) the rest of the chain; a success carries the set unchanged. */
    public final Result<SetEntry> validate(SetEntry set, SetValidationContext context) {
        Optional<DomainError> problem = check(set, context);
        if (problem.isPresent()) {
            return Result.failure(problem.get());
        }
        return next == null ? Result.success(set) : next.validate(set, context);
    }

    /** Checks one rule: the error if the set breaks it, empty if the set is fine. */
    protected abstract Optional<DomainError> check(SetEntry set, SetValidationContext context);
}
