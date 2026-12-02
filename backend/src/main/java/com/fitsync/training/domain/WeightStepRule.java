package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;
import java.util.Optional;

/**
 * The weight must be reachable with the exercise's weight step: with a 2.5 kg step (two 1.25 kg plates) a barbell
 * can hold 100 or 102.5 kg, but not 101 kg. A weight off the step is a typing mistake, and it would also make the
 * progression engine, which adds whole steps, suggest weights that cannot be loaded.
 */
public final class WeightStepRule extends SetValidationHandler {

    @Override
    protected Optional<DomainError> check(SetEntry set, SetValidationContext context) {
        Weight step = context.exercise().weightStep();
        return set.weight().isMultipleOf(step)
                ? Optional.empty()
                : Optional.of(TrainingErrors.setWeightNotOnStep(step));
    }
}
