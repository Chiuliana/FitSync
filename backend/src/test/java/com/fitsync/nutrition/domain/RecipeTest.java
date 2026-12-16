package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Composite pattern (pattern 5), FR-11: a recipe made of foods and sub-recipes, whose macros are added up recursively.
 * The numbers are a real breakfast, so every expected value can be checked by hand.
 */
class RecipeTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());

    private static final Food OATS = food("Oats, rolled", "379", "13.2", "67.7", "6.5");
    private static final Food MILK = food("Milk, semi-skimmed 1.5%", "47", "3.4", "4.8", "1.5");
    private static final Food BANANA = food("Banana", "89", "1.1", "22.8", "0.3");
    private static final Food WHEY = food("Whey protein powder", "400", "80", "8", "6");

    // --- the Leaf

    @Test
    void aFoodPortionIsTheFoodsValuesPer100gScaledToTheAmount() {
        // 40 g = 0.4 × the values per 100 g
        assertThat(new FoodPortion(OATS, Grams.of("40")).macros()).isEqualTo(Macros.of("151.6", "5.28", "27.08", "2.6"));
        assertThat(new FoodPortion(MILK, Grams.of("200")).macros()).isEqualTo(Macros.of("94", "6.8", "9.6", "3"));
        assertThat(new FoodPortion(OATS, Grams.of("40")).weight()).isEqualTo(Grams.of("40"));
    }

    // --- the Composite

    @Test
    void aRecipeIsTheSumOfItsParts() {
        var porridge = porridge();

        //            oats 40 g     milk 200 g   banana 120 g
        // kcal       151.60    +   94.00    +   106.80   = 352.40
        // protein      5.28    +    6.80    +     1.32   =  13.40
        // carbs       27.08    +    9.60    +    27.36   =  64.04
        // fat          2.60    +    3.00    +     0.36   =   5.96
        assertThat(porridge.macros()).isEqualTo(Macros.of("352.4", "13.4", "64.04", "5.96"));
        assertThat(porridge.weight()).isEqualTo(Grams.of("360"));
        assertThat(porridge.items()).hasSize(3);
    }

    @Test
    void aRecipeMayNotWeighMoreThanAnAmountCan() {
        var batch = recipe("Batch", new FoodPortion(OATS, Grams.of("6000")));

        assertThat(batch.add(new FoodPortion(MILK, Grams.of("4000.01"))))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_TOO_HEAVY));
        assertThat(batch.weight()).isEqualTo(Grams.of("6000"));                      // a refusal changes nothing
        assertThat(batch.add(new FoodPortion(MILK, Grams.of("4000"))).isSuccess()).isTrue();
        assertThat(batch.weight()).isEqualTo(Grams.of("10000"));
    }

    @Test
    void aSubRecipeIsAddedUpThroughItsOwnParts() {
        var bowl = Recipe.create(RecipeId.newId(), ANA, "Protein breakfast bowl");
        bowl.add(new RecipePortion(porridge(), Grams.of("180")));    // half of the 360 g porridge
        bowl.add(new FoodPortion(WHEY, Grams.of("30")));

        //            half porridge   whey 30 g
        // kcal       176.20      +   120.00   = 296.20
        // protein      6.70      +    24.00   =  30.70
        // carbs       32.02      +     2.40   =  34.42
        // fat          2.98      +     1.80   =   4.78
        assertThat(bowl.macros()).isEqualTo(Macros.of("296.2", "30.7", "34.42", "4.78"));
        assertThat(bowl.weight()).isEqualTo(Grams.of("210"));
    }

    @Test
    void theTreeCanBeAnyNumberOfLevelsDeep() {
        var level1 = recipe("Level 1", new FoodPortion(OATS, Grams.of("100")));
        var level2 = recipe("Level 2", new RecipePortion(level1, Grams.of("100")));
        var level3 = recipe("Level 3", new RecipePortion(level2, Grams.of("50")));

        // 50 g of level 2 = 50 g of level 1 = 50 g of oats
        assertThat(level3.macros()).isEqualTo(new FoodPortion(OATS, Grams.of("50")).macros());
    }

    @Test
    void foodsAndRecipesAreTreatedTheSameWay() {
        // The essence of Composite: one list, one loop, no "is it a food or a recipe?".
        List<NutritionItem> items = List.of(new FoodPortion(BANANA, Grams.of("120")), porridge(),
                new RecipePortion(porridge(), Grams.of("36")));

        Macros total = items.stream().map(NutritionItem::macros).reduce(Macros.ZERO, Macros::plus);

        // banana 106.8 + whole porridge 352.4 + a tenth of a porridge 35.24
        assertThat(total.kcal()).isEqualByComparingTo("494.44");
    }

    @Test
    void aRecipeGivesItsValuesPer100gSoAMealCanUseAnyAmount() {
        // 352.4 kcal in 360 g → 97.89 kcal per 100 g
        assertThat(porridge().per100g()).isEqualTo(Macros.of("97.89", "3.72", "17.79", "1.66"));
    }

    // --- rules

    @Test
    void aRecipeCannotContainItselfDirectly() {
        var porridge = porridge();

        assertThat(porridge.add(new RecipePortion(porridge, Grams.of("100"))))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_CONTAINS_ITSELF));
        assertThat(porridge.items()).hasSize(3);
    }

    @Test
    void aRecipeCannotContainItselfThroughASubRecipe() {
        var porridge = porridge();
        var bowl = recipe("Bowl", new RecipePortion(porridge, Grams.of("180")));
        var brunch = recipe("Brunch", new RecipePortion(bowl, Grams.of("100")));

        // porridge → (brunch → bowl → porridge) would never end
        assertThat(porridge.add(new RecipePortion(brunch, Grams.of("50"))))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_CONTAINS_ITSELF));
    }

    @Test
    void theSameSubRecipeMayAppearTwiceWithoutBeingACycle() {
        var porridge = porridge();
        var bowl = recipe("Double porridge", new RecipePortion(porridge, Grams.of("100")));

        assertThat(bowl.add(new RecipePortion(porridge, Grams.of("100")))).isEqualTo(Result.success(bowl));
    }

    @Test
    void aRecipeHasALimitOfIngredients() {
        var big = Recipe.create(RecipeId.newId(), ANA, "Big");
        for (int i = 0; i < Recipe.MAX_ITEMS; i++) {
            big.add(new FoodPortion(OATS, Grams.of("1")));
        }

        assertThat(big.add(new FoodPortion(OATS, Grams.of("1"))))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_TOO_MANY_ITEMS));
    }

    @Test
    void anEmptyRecipeHasNoMacrosNoWeightAndCannotBeUsedAsASubRecipe() {
        var empty = Recipe.create(RecipeId.newId(), ANA, "Nothing yet");

        assertThat(empty.isEmpty()).isTrue();
        assertThat(empty.macros()).isEqualTo(Macros.ZERO);
        assertThatIllegalStateException().isThrownBy(empty::weight);
        assertThatIllegalArgumentException().isThrownBy(() -> new RecipePortion(empty, Grams.of("10")));
    }

    @Test
    void aRecipeHasAnOwnerAndAName() {
        var recipe = Recipe.create(RecipeId.newId(), ANA, "  Porridge ");

        assertThat(recipe.name()).isEqualTo("Porridge");
        assertThat(recipe.ownerId()).isEqualTo(ANA);
        assertThatIllegalArgumentException().isThrownBy(() -> Recipe.create(RecipeId.newId(), ANA, " "));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Recipe.create(RecipeId.newId(), ANA, "x".repeat(Recipe.MAX_NAME_LENGTH + 1)));
    }

    // --- helpers

    private static Recipe porridge() {
        return recipe("Porridge", new FoodPortion(OATS, Grams.of("40")), new FoodPortion(MILK, Grams.of("200")),
                new FoodPortion(BANANA, Grams.of("120")));
    }

    private static Recipe recipe(String name, NutritionItem... items) {
        var recipe = Recipe.create(RecipeId.newId(), ANA, name);
        for (var item : items) {
            recipe.add(item).orElseThrow();
        }
        return recipe;
    }

    private static Food food(String name, String kcal, String protein, String carbs, String fat) {
        return Food.local(FoodId.newId(), name, Macros.of(kcal, protein, carbs, fat));
    }
}
