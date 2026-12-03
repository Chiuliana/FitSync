package com.fitsync.nutrition.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the nutrition family of keeping the weight (FR-12). The calories
 * the body burns, no more and no less; protein 1.8 g/kg; fat at 30 %, the middle of the healthy range. Also the
 * family of a client who has not chosen a goal.
 */
public final class MaintainProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.MAINTAIN;
    }

    @Override
    public CalorieAdjustment calorieAdjustment() {
        return CalorieAdjustment.of("0");
    }

    @Override
    public MacroSplit macroSplit() {
        return MacroSplit.of("1.8", "0.30");
    }
}
