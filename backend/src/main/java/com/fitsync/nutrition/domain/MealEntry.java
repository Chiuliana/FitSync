package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Something a client ate: an amount of a food, an amount of one of their recipes, or a manual entry with the macros
 * typed in (FR-10; specification, section 9: MealEntry).
 * <p>
 * <b>The macros are worked out once, when the meal is logged, and kept with the entry.</b> A food portion and a
 * recipe portion are the Composite's own {@link FoodPortion} and {@link RecipePortion}, so a meal of "250 g of
 * porridge" is added up exactly like a sub-recipe. Keeping the result means a day's history never changes
 * afterwards, even if the recipe is edited (Phase 2) or a product's values are corrected; the food or recipe id is
 * kept too, to show where the numbers came from.
 */
public final class MealEntry extends AggregateRoot<MealEntryId> {

    public static final int MAX_NAME_LENGTH = 150;
    /** A manual entry is one meal: more than this is a typing mistake (10 000 kcal, 1 kg of one macronutrient). */
    static final BigDecimal MAX_MANUAL_KCAL = new BigDecimal("10000");
    static final BigDecimal MAX_MANUAL_GRAMS = new BigDecimal("1000");

    /** Where the numbers came from. */
    public enum Source { FOOD, RECIPE, MANUAL }

    private final ClientId ownerId;
    private final LogDate date;
    private final MealType mealType;
    private final Source source;
    private final FoodId foodId;
    private final RecipeId recipeId;
    private final String name;
    private final Grams grams;
    private final Macros macros;
    private final Instant loggedAt;

    private MealEntry(MealEntryId id, ClientId ownerId, LogDate date, MealType mealType, Source source, FoodId foodId,
                      RecipeId recipeId, String name, Grams grams, Macros macros, Instant loggedAt) {
        super(id);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.mealType = Objects.requireNonNull(mealType, "mealType must not be null");
        this.source = Objects.requireNonNull(source, "source must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.macros = Objects.requireNonNull(macros, "macros must not be null");
        this.loggedAt = Objects.requireNonNull(loggedAt, "loggedAt must not be null");
        this.foodId = foodId;
        this.recipeId = recipeId;
        this.grams = grams;
        if ((source == Source.FOOD) != (foodId != null) || (source == Source.RECIPE) != (recipeId != null)
                || (source != Source.MANUAL && grams == null)) {
            throw new IllegalArgumentException("A " + source + " meal entry has the wrong references or no grams");
        }
    }

    /** {@code grams} of a food: its values per 100 g, scaled (the Composite's Leaf). */
    public static MealEntry ofFood(MealEntryId id, ClientId owner, LogDate date, MealType type, Food food, Grams grams,
                                   Instant loggedAt) {
        var portion = new FoodPortion(food, grams);
        return new MealEntry(id, owner, date, type, Source.FOOD, food.id(), null, food.name(), grams,
                portion.macros(), loggedAt);
    }

    /** {@code grams} of one of the client's recipes: its share of the whole tree (the Composite). */
    public static MealEntry ofRecipe(MealEntryId id, ClientId owner, LogDate date, MealType type, Recipe recipe,
                                     Grams grams, Instant loggedAt) {
        if (!recipe.isOwnedBy(owner)) {
            throw new IllegalArgumentException("Recipe " + recipe.id() + " is not the client's own");
        }
        var portion = new RecipePortion(recipe, grams);
        return new MealEntry(id, owner, date, type, Source.RECIPE, null, recipe.id(), recipe.name(), grams,
                portion.macros(), loggedAt);
    }

    /**
     * A meal typed in by hand, "Restaurant pasta, 850 kcal ...": the macros of what was eaten, not per 100 g. The
     * grams are optional.
     */
    public static Result<MealEntry> manual(MealEntryId id, ClientId owner, LogDate date, MealType type, String name,
                                           Macros macros, Grams grams, Instant loggedAt) {
        if (name == null || name.isBlank() || name.strip().length() > MAX_NAME_LENGTH) {
            return Result.failure(NutritionErrors.MEAL_NAME_INVALID);
        }
        if (macros.kcal().compareTo(MAX_MANUAL_KCAL) > 0 || macros.proteinG().compareTo(MAX_MANUAL_GRAMS) > 0
                || macros.carbsG().compareTo(MAX_MANUAL_GRAMS) > 0 || macros.fatG().compareTo(MAX_MANUAL_GRAMS) > 0) {
            return Result.failure(NutritionErrors.MACROS_INVALID);
        }
        return Result.success(new MealEntry(id, owner, date, type, Source.MANUAL, null, null, name.strip(), grams,
                macros, loggedAt));
    }

    /** Rebuilds a stored entry, with the macros worked out when it was logged. */
    public static MealEntry reconstitute(MealEntryId id, ClientId owner, LogDate date, MealType type, Source source,
                                         FoodId foodId, RecipeId recipeId, String name, Grams grams, Macros macros,
                                         Instant loggedAt) {
        return new MealEntry(id, owner, date, type, source, foodId, recipeId, name, grams, macros, loggedAt);
    }

    public ClientId ownerId() {
        return ownerId;
    }

    public LogDate date() {
        return date;
    }

    public MealType mealType() {
        return mealType;
    }

    public Source source() {
        return source;
    }

    public Optional<FoodId> foodId() {
        return Optional.ofNullable(foodId);
    }

    public Optional<RecipeId> recipeId() {
        return Optional.ofNullable(recipeId);
    }

    public String name() {
        return name;
    }

    public Optional<Grams> grams() {
        return Optional.ofNullable(grams);
    }

    public Macros macros() {
        return macros;
    }

    public Instant loggedAt() {
        return loggedAt;
    }
}
