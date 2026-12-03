package com.fitsync.nutrition.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the nutrition family of a bulk (FR-12). A lean 10 % surplus:
 * enough to build muscle, small enough to limit fat gain; protein 1.8 g/kg, since a surplus already spares protein;
 * fat at a quarter of the calories, so the extra goes to carbohydrates, the fuel for heavier training.
 */
public final class BulkProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.BULK;
    }

    @Override
    public CalorieAdjustment calorieAdjustment() {
        return CalorieAdjustment.of("10");
    }

    @Override
    public MacroSplit macroSplit() {
        return MacroSplit.of("1.8", "0.25");
    }
}
