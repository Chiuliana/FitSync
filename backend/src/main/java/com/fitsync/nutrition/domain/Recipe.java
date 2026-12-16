package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <b>Composite pattern, the Composite</b>: a client's recipe, made of foods and other recipes, whose macros are the
 * sum of its parts, at any depth (FR-11; specification, section 8, pattern 5).
 * <p>
 * {@link #macros()} asks each part for its macros and adds them up; when a part is a portion of another recipe, that
 * recipe asks its own parts in turn. No code anywhere walks the tree with "if it is a food ... else if it is a
 * recipe ...": each node knows how to answer for itself.
 * <p>
 * A recipe may not contain itself, directly or through its sub-recipes: the sum would never end. {@link #add} refuses
 * such a part. The sub-recipes are held as objects so the tree can be added up; they are read, never changed,
 * through this recipe.
 */
public final class Recipe extends AggregateRoot<RecipeId> implements NutritionItem {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_ITEMS = 50;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ClientId ownerId;
    private final String name;
    private final List<NutritionItem> items = new ArrayList<>();

    private Recipe(RecipeId id, ClientId ownerId, String name) {
        super(id);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank() || name.strip().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Recipe name must have 1 to " + MAX_NAME_LENGTH + " characters");
        }
        this.name = name.strip();
    }

    /** A new recipe without ingredients yet. */
    public static Recipe create(RecipeId id, ClientId owner, String name) {
        return new Recipe(id, owner, name);
    }

    /** A new recipe with a name typed by a client: an error instead of an exception when the name is not valid. */
    public static Result<Recipe> named(RecipeId id, ClientId owner, String name) {
        if (name == null || name.isBlank() || name.strip().length() > MAX_NAME_LENGTH) {
            return Result.failure(NutritionErrors.RECIPE_NAME_INVALID);
        }
        return Result.success(new Recipe(id, owner, name));
    }

    /** Whether this client may see and use the recipe: each client's recipes are their own (NFR-02). */
    public boolean isOwnedBy(ClientId client) {
        return ownerId.equals(client);
    }

    /**
     * Adds a part: a {@link FoodPortion} or a {@link RecipePortion}. Fails when the part would make the recipe contain
     * itself, when the recipe is full, or when it would weigh more than {@link Grams} allows, so {@link #weight()} always
     * has an answer.
     */
    public Result<Recipe> add(NutritionItem item) {
        Objects.requireNonNull(item, "item must not be null");
        if (items.size() >= MAX_ITEMS) {
            return Result.failure(NutritionErrors.RECIPE_TOO_MANY_ITEMS);
        }
        if (item instanceof RecipePortion portion && portion.recipe().containsOrIs(id())) {
            return Result.failure(NutritionErrors.RECIPE_CONTAINS_ITSELF);
        }
        if (totalGrams().add(item.weight().value()).compareTo(BigDecimal.valueOf(Grams.MAX)) > 0) {
            return Result.failure(NutritionErrors.RECIPE_TOO_HEAVY);
        }
        items.add(item);
        return Result.success(this);
    }

    /** Whether this recipe is the given one, or uses it somewhere in its tree. */
    boolean containsOrIs(RecipeId other) {
        return id().equals(other) || items.stream()
                .anyMatch(item -> item instanceof RecipePortion portion && portion.recipe().containsOrIs(other));
    }

    /** The sum of the parts' macros; the recursion into sub-recipes happens in their own {@code macros()}. */
    @Override
    public Macros macros() {
        return items.stream().map(NutritionItem::macros).reduce(Macros.ZERO, Macros::plus);
    }

    /** The sum of the parts' weights (raw weight: water lost in cooking is not taken into account). */
    @Override
    public Grams weight() {
        if (items.isEmpty()) {
            throw new IllegalStateException("The empty recipe " + id() + " has no weight");
        }
        return new Grams(totalGrams());
    }

    private BigDecimal totalGrams() {
        return items.stream().map(item -> item.weight().value()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** The recipe's values per 100 g, so a meal can use any amount of it like a food (step 5). */
    public Macros per100g() {
        return macros().times(HUNDRED.divide(weight().value(), 10, RoundingMode.HALF_UP));
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public ClientId ownerId() {
        return ownerId;
    }

    public String name() {
        return name;
    }

    /** The parts in the order they were added; a read-only copy. */
    public List<NutritionItem> items() {
        return List.copyOf(items);
    }
}
