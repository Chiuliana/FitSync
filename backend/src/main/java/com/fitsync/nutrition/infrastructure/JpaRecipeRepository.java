package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodPortion;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.NutritionItem;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipePortion;
import com.fitsync.nutrition.domain.RecipeRepository;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adapter: implements the domain's {@link RecipeRepository} port with JPA and PostgreSQL (FR-11).
 * <p>
 * The database keeps a recipe flat: rows of items holding a food id or a sub-recipe id. Loading rebuilds the
 * Composite tree: each food id becomes a {@link FoodPortion}, each sub-recipe id is loaded the same way, recursively,
 * and becomes a {@link RecipePortion}. A recipe used twice in the same tree is loaded once and shared.
 */
@Component
class JpaRecipeRepository implements RecipeRepository {

    private final RecipeJpaRepository jpa;
    private final FoodRepository foods;

    JpaRecipeRepository(RecipeJpaRepository jpa, FoodRepository foods) {
        this.jpa = jpa;
        this.foods = foods;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Recipe> findById(RecipeId id) {
        return jpa.findById(id.value()).map(entity -> new TreeLoader().load(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Recipe> findByOwner(ClientId owner) {
        var loader = new TreeLoader();
        return jpa.findByOwnerIdOrderByNameAsc(owner.value()).stream().map(loader::load).toList();
    }

    @Override
    @Transactional
    public void add(Recipe recipe) {
        var items = recipe.items().stream().map(JpaRecipeRepository::toRow).toList();
        jpa.save(new RecipeJpaEntity(recipe.id().value(), recipe.ownerId().value(), recipe.name(), items));
    }

    private static RecipeItemEmbeddable toRow(NutritionItem item) {
        return switch (item) {
            case FoodPortion portion -> RecipeItemEmbeddable.food(portion.food().id().value(), portion.weight().value());
            case RecipePortion portion ->
                    RecipeItemEmbeddable.subRecipe(portion.recipe().id().value(), portion.weight().value());
            default -> throw new IllegalArgumentException("A recipe part is a food or a recipe portion: " + item);
        };
    }

    /**
     * Rebuilds trees for one call. It remembers what it has loaded, so a shared sub-recipe or food is read once, and
     * which recipes are being loaded right now, so data that would form a loop (which the domain never creates) ends
     * with a clear error instead of a stack overflow.
     */
    private final class TreeLoader {

        private final Map<UUID, Recipe> loaded = new HashMap<>();
        private final Map<UUID, Food> foodsById = new HashMap<>();
        private final Deque<UUID> loading = new ArrayDeque<>();

        Recipe load(RecipeJpaEntity entity) {
            var known = loaded.get(entity.getId());
            if (known != null) {
                return known;
            }
            if (loading.contains(entity.getId())) {
                throw new IllegalStateException("Recipe " + entity.getId() + " contains itself in the database");
            }
            loading.push(entity.getId());
            var recipe = Recipe.create(new RecipeId(entity.getId()), new ClientId(entity.getOwnerId()), entity.getName());
            for (var row : entity.getItems()) {
                recipe.add(toPart(row)).orElseThrow();
            }
            loading.pop();
            loaded.put(entity.getId(), recipe);
            return recipe;
        }

        private NutritionItem toPart(RecipeItemEmbeddable row) {
            var grams = new Grams(row.getGrams());
            if (row.getFoodId() != null) {
                return new FoodPortion(food(row.getFoodId()), grams);
            }
            var subRecipe = jpa.findById(row.getSubRecipeId()).orElseThrow(() -> new IllegalStateException(
                    "Recipe item points to the missing recipe " + row.getSubRecipeId()));
            return new RecipePortion(load(subRecipe), grams);
        }

        private Food food(UUID id) {
            return foodsById.computeIfAbsent(id, key -> foods.findById(new FoodId(key)).orElseThrow(
                    () -> new IllegalStateException("Recipe item points to the missing food " + key)));
        }
    }
}
