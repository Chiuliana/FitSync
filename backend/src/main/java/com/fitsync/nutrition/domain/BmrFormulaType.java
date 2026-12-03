package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The name of each {@link BmrFormula}, for storing the client's choice and reading it from a request (FR-12). Each
 * name knows its strategy, so choosing a formula is {@code type.formula()}: there is no {@code switch} anywhere.
 */
public enum BmrFormulaType {
    MIFFLIN_ST_JEOR(MifflinStJeor::new),
    HARRIS_BENEDICT(HarrisBenedict::new),
    KATCH_MCARDLE(KatchMcArdle::new);

    /** The formula used when the client has not chosen one: the most accurate for most adults. */
    public static final BmrFormulaType DEFAULT = MIFFLIN_ST_JEOR;

    private final Supplier<BmrFormula> strategy;

    BmrFormulaType(Supplier<BmrFormula> strategy) {
        this.strategy = strategy;
    }

    /** The strategy for this name. The strategies hold no state, so a new one each time costs nothing. */
    public BmrFormula formula() {
        return strategy.get();
    }

    /** A formula name typed by a client, in any letter case. */
    public static Result<BmrFormulaType> parse(String raw) {
        if (raw == null) {
            return Result.failure(NutritionErrors.FORMULA_UNKNOWN);
        }
        try {
            return Result.success(valueOf(raw.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Result.failure(NutritionErrors.FORMULA_UNKNOWN);
        }
    }
}
