package com.fitsync.nutrition.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-11: creating and reading a client's recipes; the client's recipes are their own (NFR-02). */
class RecipeHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    private static final Food OATS = Food.local(FoodId.newId(), "Oats, rolled", Macros.of("379", "13.2", "67.7", "6.5"));
    private static final Food MILK = Food.local(FoodId.newId(), "Milk, semi-skimmed 1.5%", Macros.of("47", "3.4", "4.8", "1.5"));
    private static final Food BANANA = Food.local(FoodId.newId(), "Banana", Macros.of("89", "1.1", "22.8", "0.3"));

    private final InMemoryRecipes recipes = new InMemoryRecipes();
    private final CreateRecipeHandler create = new CreateRecipeHandler(recipes, new InMemoryFoods(OATS, MILK, BANANA));
    private final GetRecipeHandler get = new GetRecipeHandler(recipes);

    @Test
    void createsARecipeAndAnswersWithItsComputedMacros() {
        RecipeView porridge = createPorridge(ANA);

        assertThat(porridge.name()).isEqualTo("Porridge");
        assertThat(porridge.weightG()).isEqualByComparingTo("360");
        assertThat(porridge.total()).isEqualTo(macros("352.40", "13.40", "64.04", "5.96"));
        assertThat(porridge.per100g().kcal()).isEqualByComparingTo("97.89");
        assertThat(porridge.items()).extracting(RecipeView.ItemView::name)
                .containsExactly("Oats, rolled", "Milk, semi-skimmed 1.5%", "Banana");
        assertThat(porridge.items().getFirst()).satisfies(oats -> {
            assertThat(oats.kind()).isEqualTo("FOOD");
            assertThat(oats.foodId()).isEqualTo(OATS.id().value());
            assertThat(oats.recipeId()).isNull();
            assertThat(oats.macros().kcal()).isEqualByComparingTo("151.60");
        });
        assertThat(recipes.stored).hasSize(1);
    }

    @Test
    void usesOneOfTheClientsRecipesAsASubRecipe() {
        RecipeView porridge = createPorridge(ANA);

        RecipeView bowl = create.handle(new CreateRecipeCommand(ANA, "Half porridge",
                List.of(recipe(porridge.id(), "180")))).orElseThrow();

        assertThat(bowl.total().kcal()).isEqualByComparingTo("176.20");
        assertThat(bowl.items().getFirst().kind()).isEqualTo("RECIPE");
        assertThat(bowl.items().getFirst().recipeId()).isEqualTo(porridge.id());
    }

    @Test
    void anotherClientsRecipeCannotBeUsedOrSeenAndLooksLikeItDoesNotExist() {
        RecipeView anasPorridge = createPorridge(ANA);

        assertThat(create.handle(new CreateRecipeCommand(BOB, "Copy", List.of(recipe(anasPorridge.id(), "100")))))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_NOT_FOUND));
        assertThat(get.handle(new GetRecipeQuery(BOB, anasPorridge.id())))
                .isEqualTo(Result.failure(NutritionErrors.RECIPE_NOT_FOUND));
        assertThat(get.handle(new GetRecipeQuery(ANA, anasPorridge.id())).orElseThrow()).isEqualTo(anasPorridge);
    }

    @Test
    void refusesInvalidRequestsAndSavesNothing() {
        var oats = food(OATS.id().value(), "40");

        assertRefused(new CreateRecipeCommand(ANA, "Empty", List.of()), NutritionErrors.RECIPE_EMPTY);
        assertRefused(new CreateRecipeCommand(ANA, "No list", null), NutritionErrors.RECIPE_EMPTY);
        assertRefused(new CreateRecipeCommand(ANA, " ", List.of(oats)), NutritionErrors.RECIPE_NAME_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, null, List.of(oats)), NutritionErrors.RECIPE_NAME_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "x".repeat(Recipe.MAX_NAME_LENGTH + 1), List.of(oats)),
                NutritionErrors.RECIPE_NAME_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "Both", List.of(new CreateRecipeCommand.Item(OATS.id().value(),
                UUID.randomUUID(), new BigDecimal("40")))), NutritionErrors.RECIPE_ITEM_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "Neither", List.of(new CreateRecipeCommand.Item(null, null,
                new BigDecimal("40")))), NutritionErrors.RECIPE_ITEM_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "Null item", Arrays.asList(oats, null)),
                NutritionErrors.RECIPE_ITEM_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "No grams", List.of(food(OATS.id().value(), null))),
                NutritionErrors.GRAMS_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "Zero grams", List.of(food(OATS.id().value(), "0"))),
                NutritionErrors.GRAMS_INVALID);
        assertRefused(new CreateRecipeCommand(ANA, "Unknown food", List.of(oats, food(UUID.randomUUID(), "10"))),
                NutritionErrors.FOOD_NOT_FOUND);
        assertRefused(new CreateRecipeCommand(ANA, "Unknown recipe", List.of(recipe(UUID.randomUUID(), "10"))),
                NutritionErrors.RECIPE_NOT_FOUND);
        assertRefused(new CreateRecipeCommand(ANA, "Too big",
                Collections.nCopies(Recipe.MAX_ITEMS + 1, oats)), NutritionErrors.RECIPE_TOO_MANY_ITEMS);

        assertThat(recipes.stored).isEmpty();
    }

    @Test
    void listsOnlyTheClientsOwnRecipesByName() {
        create.handle(new CreateRecipeCommand(ANA, "Smoothie", List.of(food(BANANA.id().value(), "120"))));
        createPorridge(ANA);
        createPorridge(BOB);

        assertThat(get.list(ANA)).extracting(RecipeView::name).containsExactly("Porridge", "Smoothie");
        assertThat(get.list(UUID.randomUUID())).isEmpty();
    }

    // --- helpers

    private RecipeView createPorridge(UUID client) {
        return create.handle(new CreateRecipeCommand(client, "Porridge", List.of(food(OATS.id().value(), "40"),
                food(MILK.id().value(), "200"), food(BANANA.id().value(), "120")))).orElseThrow();
    }

    private void assertRefused(CreateRecipeCommand command, DomainError error) {
        assertThat(create.handle(command)).as(command.name()).isEqualTo(Result.failure(error));
    }

    private static CreateRecipeCommand.Item food(UUID id, String grams) {
        return new CreateRecipeCommand.Item(id, null, grams == null ? null : new BigDecimal(grams));
    }

    private static CreateRecipeCommand.Item recipe(UUID id, String grams) {
        return new CreateRecipeCommand.Item(null, id, new BigDecimal(grams));
    }

    private static RecipeView.MacrosView macros(String kcal, String protein, String carbs, String fat) {
        return new RecipeView.MacrosView(new BigDecimal(kcal), new BigDecimal(protein), new BigDecimal(carbs),
                new BigDecimal(fat));
    }

    private static final class InMemoryRecipes implements RecipeRepository {
        final Map<RecipeId, Recipe> stored = new LinkedHashMap<>();

        @Override
        public Optional<Recipe> findById(RecipeId id) {
            return Optional.ofNullable(stored.get(id));
        }

        @Override
        public List<Recipe> findByOwner(ClientId owner) {
            return stored.values().stream().filter(recipe -> recipe.isOwnedBy(owner))
                    .sorted(Comparator.comparing(Recipe::name)).toList();
        }

        @Override
        public void add(Recipe recipe) {
            stored.put(recipe.id(), recipe);
        }
    }

    private static final class InMemoryFoods implements FoodRepository {
        final List<Food> stored;

        InMemoryFoods(Food... foods) {
            stored = new ArrayList<>(List.of(foods));
        }

        @Override
        public List<Food> search(FoodSearch search, int limit) {
            return List.of();
        }

        @Override
        public Optional<Food> findById(FoodId id) {
            return stored.stream().filter(food -> food.id().equals(id)).findFirst();
        }

        @Override
        public List<Food> findByExternalIds(Collection<String> externalIds) {
            return List.of();
        }

        @Override
        public void add(Food food) {
            stored.add(food);
        }
    }
}
