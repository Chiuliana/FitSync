package com.fitsync.nutrition.domain;

/**
 * <b>Composite pattern, the Component</b>: anything a recipe can be made of, and a recipe itself (FR-11; specification,
 * section 8, pattern 5).
 * <p>
 * A recipe contains foods and other recipes, and those recipes contain foods and recipes again: a tree of any depth.
 * Through this interface the code that adds up a recipe asks every part the same two questions and never checks
 * whether the part is a single food or a whole recipe. The recursion happens by itself: a {@link Recipe} answers by
 * asking its own parts.
 *
 * @see FoodPortion the Leaf: an amount of one food
 * @see Recipe the Composite: a named list of items
 * @see RecipePortion an amount of a recipe, used as a sub-recipe
 */
public interface NutritionItem {

    /** The energy and macronutrients of the whole item. */
    Macros macros();

    /** How much the item weighs, in grams; for a recipe, the total of its parts. */
    Grams weight();
}
