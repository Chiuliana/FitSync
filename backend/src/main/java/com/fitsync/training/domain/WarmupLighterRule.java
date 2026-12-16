package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Every warm-up set must be lighter than the heaviest working set of the exercise. A "warm-up" as heavy as the real
 * work is a working set marked by mistake, and since warm-ups are left out of the progression and the personal records,
 * that mistake would hide real work.
 * <p>
 * The order of the sets does not matter: a warm-up is compared with the working sets already logged, and a working set
 * with the warm-ups already logged. Before the first working set there is nothing to compare, so warm-ups pass; so does
 * a warm-up without added weight (a bodyweight exercise), which cannot be lighter. Removing a set is always allowed,
 * so it is not checked.
 */
public final class WarmupLighterRule extends SetValidationHandler {

    @Override
    protected Optional<DomainError> check(SetEntry set, SetValidationContext context) {
        var heaviestWorking = heaviest(set, context, other -> !other.isWarmup());
        var heaviestWarmup = heaviest(set, context, SetEntry::isWarmup).filter(Weight::isPositive);
        if (heaviestWorking.isEmpty() || heaviestWarmup.isEmpty()
                || heaviestWarmup.get().compareTo(heaviestWorking.get()) < 0) {
            return Optional.empty();
        }
        return Optional.of(set.isWarmup() ? TrainingErrors.SET_WARMUP_TOO_HEAVY
                : TrainingErrors.SET_LIGHTER_THAN_WARMUP);
    }

    /** The heaviest of the chosen sets, the one being checked included. */
    private static Optional<Weight> heaviest(SetEntry set, SetValidationContext context, Predicate<SetEntry> chosen) {
        return Stream.concat(context.otherSets().stream(), Stream.of(set)).filter(chosen).map(SetEntry::weight)
                .max(Weight::compareTo);
    }
}
