package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One row of {@code nutrition.meal_entry} (FR-10). */
@Entity
@Table(name = "meal_entry", schema = "nutrition")
class MealEntryJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    @Column(name = "meal_type", nullable = false, length = 10)
    private String mealType;

    @Column(nullable = false, length = 6)
    private String source;

    @Column(name = "food_id")
    private UUID foodId;

    @Column(name = "recipe_id")
    private UUID recipeId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(precision = 7, scale = 2)
    private BigDecimal grams;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal kcal;

    @Column(name = "protein_g", nullable = false, precision = 7, scale = 2)
    private BigDecimal proteinG;

    @Column(name = "carbs_g", nullable = false, precision = 7, scale = 2)
    private BigDecimal carbsG;

    @Column(name = "fat_g", nullable = false, precision = 7, scale = 2)
    private BigDecimal fatG;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    /** Required by JPA. */
    protected MealEntryJpaEntity() {
    }

    MealEntryJpaEntity(UUID id, UUID ownerId, LocalDate logDate, String mealType, String source, UUID foodId,
                       UUID recipeId, String name, BigDecimal grams, BigDecimal kcal, BigDecimal proteinG,
                       BigDecimal carbsG, BigDecimal fatG, Instant loggedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.logDate = logDate;
        this.mealType = mealType;
        this.source = source;
        this.foodId = foodId;
        this.recipeId = recipeId;
        this.name = name;
        this.grams = grams;
        this.kcal = kcal;
        this.proteinG = proteinG;
        this.carbsG = carbsG;
        this.fatG = fatG;
        this.loggedAt = loggedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    LocalDate getLogDate() {
        return logDate;
    }

    String getMealType() {
        return mealType;
    }

    String getSource() {
        return source;
    }

    UUID getFoodId() {
        return foodId;
    }

    UUID getRecipeId() {
        return recipeId;
    }

    String getName() {
        return name;
    }

    BigDecimal getGrams() {
        return grams;
    }

    BigDecimal getKcal() {
        return kcal;
    }

    BigDecimal getProteinG() {
        return proteinG;
    }

    BigDecimal getCarbsG() {
        return carbsG;
    }

    BigDecimal getFatG() {
        return fatG;
    }

    Instant getLoggedAt() {
        return loggedAt;
    }
}
