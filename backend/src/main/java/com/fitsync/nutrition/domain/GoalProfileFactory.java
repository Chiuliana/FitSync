package com.fitsync.nutrition.domain;

/**
 * <b>Abstract Factory pattern</b>, Nutrition's half: creates the calorie adjustment and the macro split that suit the
 * client's goal (FR-12; specification, section 8, pattern 4).
 * <p>
 * <b>The problem.</b> A goal asks for a consistent family. A cut eats less <i>and</i> needs more protein to keep its
 * muscle; a bulk eats more and can spend the extra on carbohydrates. Chosen one by one, a cut's deficit could end up
 * with a bulk's protein, and nothing would notice.
 * <p>
 * <b>The solution.</b> One factory per goal creates the whole family, and the code that works out a target receives a
 * factory: it can only get matching products. A new goal (say, a slow "recomposition") is a new factory, and no
 * caller changes.
 * <p>
 * <b>Two halves of one family.</b> The specification's family is "calorie target + progression strategy", across
 * Nutrition and Training. Modules may not share classes, so each module has its half: this one creates the calorie
 * products, Training's {@code GoalProfileFactory} the progression strategies. Both read the same goal from
 * {@code identity.contracts}. Training reads it at every workout; Nutrition stores its result, so it works the target
 * out again when Identity announces another goal ({@code GoalChanged}), and the halves keep matching;
 * {@code GoalFamiliesTests} fails the build when a goal is missing from one of them.
 * <p>
 * <b>Roles:</b> AbstractFactory = this interface; ConcreteFactory = {@link CutProfileFactory},
 * {@link BulkProfileFactory}, {@link MaintainProfileFactory}; Products = {@link CalorieAdjustment},
 * {@link MacroSplit} (values that differ by their numbers, so they need no subclasses); Client = {@link NutritionTarget#calculate}.
 */
public interface GoalProfileFactory {

    /** The goal whose family this factory creates. */
    Goal goal();

    CalorieAdjustment calorieAdjustment();

    MacroSplit macroSplit();
}
