package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;
import java.util.Optional;

/**
 * A set on a barbell, dumbbell, machine or cable needs a weight greater than zero. Only bodyweight exercises may be
 * logged with 0 kg, which means "no added weight" (a pull-up without a belt).
 */
public final class WeightRequiredRule extends SetValidationHandler {

    @Override
    protected Optional<DomainError> check(SetEntry set, SetValidationContext context) {
        boolean bodyweight = context.exercise().equipment() == Equipment.BODYWEIGHT;
        return bodyweight || set.weight().isPositive()
                ? Optional.empty()
                : Optional.of(TrainingErrors.SET_WEIGHT_REQUIRED);
    }
}
