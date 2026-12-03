package com.fitsync.nutrition.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the nutrition family of a cut (FR-12). A 20 % deficit, which
 * loses fat at a steady pace (about 0.5–1 % of body weight a week) without crashing; protein high, 2.2 g/kg, to keep
 * muscle while eating less; fat at a quarter of the calories, so carbohydrates are left for training.
 */
public final class CutProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.CUT;
    }

    @Override
    public CalorieAdjustment calorieAdjustment() {
        return CalorieAdjustment.of("-20");
    }

    @Override
    public MacroSplit macroSplit() {
        return MacroSplit.of("2.2", "0.25");
    }
}
