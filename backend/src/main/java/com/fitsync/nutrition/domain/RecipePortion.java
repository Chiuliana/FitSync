package com.fitsync.nutrition.domain;

import java.math.RoundingMode;
import java.util.Objects;

/**
 * An amount of a recipe, used inside another recipe: "180 g of porridge" in a breakfast bowl (FR-11; specification,
 * section 9: a recipe item is a food <i>or a sub-recipe</i>, with grams).
 * <p>
 * Its macros are the recipe's, scaled by the share of the recipe's weight that is used: 180 g of a 360 g porridge is
 * half of everything. It is a {@link NutritionItem} like any other, so a recipe adds it up without knowing it hides a
 * whole tree.
 */
public record RecipePortion(Recipe recipe, Grams weight) implements NutritionItem {

    public RecipePortion {
        Objects.requireNonNull(recipe, "recipe must not be null");
        Objects.requireNonNull(weight, "weight must not be null");
        if (recipe.isEmpty()) {
            throw new IllegalArgumentException("A portion of the empty recipe " + recipe.id() + " has no macros");
        }
    }

    @Override
    public Macros macros() {
        var share = weight.value().divide(recipe.weight().value(), 10, RoundingMode.HALF_UP);
        return recipe.macros().times(share);
    }
}
