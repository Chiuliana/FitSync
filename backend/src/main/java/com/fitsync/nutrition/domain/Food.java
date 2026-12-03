package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * A food of the catalogue, with its energy and macronutrients <b>per 100 g</b> (FR-10; specification, section 9).
 * Per 100 g is how food labels and food databases give the values, so a portion of any size is calculated from it.
 * <p>
 * A food comes either from the local seed, or from Open Food Facts (step 2), in which case it keeps the external
 * id it has there, so the same product is never stored twice.
 */
public final class Food extends AggregateRoot<FoodId> {

    public static final int MAX_NAME_LENGTH = 150;

    /** Fat has the most energy, about 9 kcal per gram: no food has more than 900 kcal per 100 g. */
    static final BigDecimal MAX_KCAL_PER_100G = new BigDecimal("900");
    private static final BigDecimal HUNDRED_GRAMS = new BigDecimal("100");

    private final String name;
    private final Macros per100g;
    private final String externalId;    // null for a food of the local catalogue

    private Food(FoodId id, String name, Macros per100g, String externalId) {
        super(id);
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Food name must have 1 to " + MAX_NAME_LENGTH + " characters");
        }
        Objects.requireNonNull(per100g, "per100g must not be null");
        if (per100g.totalGrams().compareTo(HUNDRED_GRAMS) > 0) {
            throw new IllegalArgumentException("100 g of food cannot hold more than 100 g of macronutrients: "
                    + per100g);
        }
        if (per100g.kcal().compareTo(MAX_KCAL_PER_100G) > 0) {
            throw new IllegalArgumentException("No food has more than " + MAX_KCAL_PER_100G + " kcal per 100 g: "
                    + per100g.kcal());
        }
        if (externalId != null && externalId.isBlank()) {
            throw new IllegalArgumentException("An external id must not be blank");
        }
        this.name = name.strip();
        this.per100g = per100g;
        this.externalId = externalId;
    }

    /** A food of the local catalogue. */
    public static Food local(FoodId id, String name, Macros per100g) {
        return new Food(id, name, per100g, null);
    }

    /** A food found in an external food database, identified there by {@code externalId} (FR-10). */
    public static Food external(FoodId id, String name, Macros per100g, String externalId) {
        return new Food(id, name, per100g, Objects.requireNonNull(externalId, "externalId must not be null"));
    }

    /** A food loaded from the database; {@code externalId} is {@code null} for a local one. */
    public static Food reconstitute(FoodId id, String name, Macros per100g, String externalId) {
        return new Food(id, name, per100g, externalId);
    }

    public String name() {
        return name;
    }

    public Macros per100g() {
        return per100g;
    }

    /** The product's id in the external food database; empty for a food of the local catalogue. */
    public Optional<String> externalId() {
        return Optional.ofNullable(externalId);
    }
}
