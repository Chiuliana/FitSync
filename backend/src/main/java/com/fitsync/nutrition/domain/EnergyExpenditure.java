package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * <b>Strategy pattern, the Context</b>: how much energy a client burns in a day (FR-12), worked out with the formula
 * they chose.
 * <ul>
 *   <li><b>BMR</b>: the energy burned at complete rest, from the chosen {@link BmrFormula};</li>
 *   <li><b>TDEE</b> (total daily energy expenditure): the BMR times the {@link ActivityLevel}'s multiplier, the
 *   calories that keep the weight the same. The goal (cut, bulk, maintain) adjusts it in step 8.</li>
 * </ul>
 * Both are rounded half up to whole kcal at the very end, so rounding the BMR never shifts the TDEE.
 *
 * @param formula which formula gave these numbers
 */
public record EnergyExpenditure(BmrFormulaType formula, int bmrKcal, int tdeeKcal) implements ValueObject {

    public EnergyExpenditure {
        Objects.requireNonNull(formula, "formula must not be null");
        if (bmrKcal <= 0 || tdeeKcal < bmrKcal) {
            throw new IllegalArgumentException("Expected 0 < BMR <= TDEE: " + bmrKcal + ", " + tdeeKcal);
        }
    }

    /** Asks the formula for the BMR, without knowing which formula it is, and applies the activity level. */
    public static Result<EnergyExpenditure> of(BmrFormula formula, BodyStats body, ActivityLevel activity) {
        return formula.bmr(body).map(bmr -> new EnergyExpenditure(formula.type(), wholeKcal(bmr),
                wholeKcal(bmr.multiply(activity.multiplier()))));
    }

    private static int wholeKcal(BigDecimal kcal) {
        return kcal.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
