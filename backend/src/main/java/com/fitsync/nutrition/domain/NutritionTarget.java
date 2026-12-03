package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * A client's daily calorie and macro target (FR-12): the energy they burn ({@link EnergyExpenditure}, from the chosen
 * formula, pattern 10), adjusted and split by their goal's family ({@link GoalProfileFactory}, pattern 4). The two
 * patterns meet here, and neither knows the other's concrete classes.
 *
 * @param formula the BMR formula the target was worked out with
 */
public record NutritionTarget(Goal goal, BmrFormulaType formula, int kcal, int proteinG, int carbsG, int fatG)
        implements ValueObject {

    public NutritionTarget {
        Objects.requireNonNull(goal, "goal must not be null");
        Objects.requireNonNull(formula, "formula must not be null");
        if (kcal <= 0 || proteinG <= 0 || carbsG < 0 || fatG <= 0) {
            throw new IllegalArgumentException("A target needs positive kcal, protein and fat: " + kcal);
        }
    }

    /**
     * The client of the Abstract Factory: asks the goal's factory for its products and uses them together, without
     * knowing which goal it is.
     */
    public static NutritionTarget calculate(EnergyExpenditure energy, BigDecimal weightKg, GoalProfileFactory goal) {
        int kcal = goal.calorieAdjustment().targetKcal(energy);
        var grams = goal.macroSplit().split(kcal, weightKg);
        return new NutritionTarget(goal.goal(), energy.formula(), kcal, grams.proteinG(), grams.carbsG(),
                grams.fatG());
    }
}
