package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

/** One row of {@code nutrition.recipe_item}: a food or a sub-recipe (exactly one is set) and its grams (FR-11). */
@Embeddable
class RecipeItemEmbeddable {

    @Column(name = "food_id")
    private UUID foodId;

    @Column(name = "sub_recipe_id")
    private UUID subRecipeId;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal grams;

    /** Required by JPA. */
    protected RecipeItemEmbeddable() {
    }

    private RecipeItemEmbeddable(UUID foodId, UUID subRecipeId, BigDecimal grams) {
        this.foodId = foodId;
        this.subRecipeId = subRecipeId;
        this.grams = grams;
    }

    static RecipeItemEmbeddable food(UUID foodId, BigDecimal grams) {
        return new RecipeItemEmbeddable(foodId, null, grams);
    }

    static RecipeItemEmbeddable subRecipe(UUID subRecipeId, BigDecimal grams) {
        return new RecipeItemEmbeddable(null, subRecipeId, grams);
    }

    UUID getFoodId() {
        return foodId;
    }

    UUID getSubRecipeId() {
        return subRecipeId;
    }

    BigDecimal getGrams() {
        return grams;
    }
}
