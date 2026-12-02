package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;
import java.util.Optional;

/**
 * A warm-up set must be lighter than the heaviest working set already logged for the exercise. A "warm-up" as heavy
 * as the real work is a working set marked by mistake, and since warm-ups are left out of the progression and the
 * personal records, that mistake would hide real work. Working sets, and warm-ups before any working set, pass.
 */
public final class WarmupLighterRule extends SetValidationHandler {

    @Override
    protected Optional<DomainError> check(SetEntry set, SetValidationContext context) {
        if (!set.isWarmup()) {
            return Optional.empty();
        }
        return context.otherSets().stream()
                .filter(other -> !other.isWarmup())
                .map(SetEntry::weight)
                .max(Weight::compareTo)
                .filter(heaviestWorking -> set.weight().compareTo(heaviestWorking) >= 0)
                .map(_ -> TrainingErrors.SET_WARMUP_TOO_HEAVY);
    }
}
