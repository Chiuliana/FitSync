package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.FoodPortion;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.NutritionItem;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipePortion;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * A recipe in plain types for the web layer (FR-11): its total macros, its values per 100 g, and each ingredient with
 * its own macros, all computed by the Composite.
 *
 * @param weightG the total raw weight of the ingredients
 */
public record RecipeView(UUID id, String name, BigDecimal weightG, MacrosView total, MacrosView per100g,
                         List<ItemView> items) {

    /** Energy in kcal, the rest in grams. */
    public record MacrosView(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {

        static MacrosView of(Macros macros) {
            return new MacrosView(macros.kcal(), macros.proteinG(), macros.carbsG(), macros.fatG());
        }
    }

    /**
     * @param kind     {@code FOOD} or {@code RECIPE}
     * @param foodId   set for a food, {@code null} for a recipe
     * @param recipeId set for a recipe, {@code null} for a food
     */
    public record ItemView(String kind, UUID foodId, UUID recipeId, String name, BigDecimal grams,
                           MacrosView macros) {

        static ItemView of(NutritionItem item) {
            var macros = MacrosView.of(item.macros());
            return switch (item) {
                case FoodPortion portion -> new ItemView("FOOD", portion.food().id().value(), null,
                        portion.food().name(), portion.weight().value(), macros);
                case RecipePortion portion -> new ItemView("RECIPE", null, portion.recipe().id().value(),
                        portion.recipe().name(), portion.weight().value(), macros);
                default -> throw new IllegalArgumentException("A recipe part is a food or a recipe portion: " + item);
            };
        }
    }

    static RecipeView of(Recipe recipe) {
        return new RecipeView(recipe.id().value(), recipe.name(), recipe.weight().value(),
                MacrosView.of(recipe.macros()), MacrosView.of(recipe.per100g()),
                recipe.items().stream().map(ItemView::of).toList());
    }
}
