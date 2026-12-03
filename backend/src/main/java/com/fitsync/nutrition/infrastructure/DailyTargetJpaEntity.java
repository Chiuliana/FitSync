package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One row of {@code nutrition.daily_target} (FR-12, FR-13). */
@Entity
@Table(name = "daily_target", schema = "nutrition")
class DailyTargetJpaEntity {

    @Id
    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(nullable = false, length = 20)
    private String formula;

    @Column(name = "body_fat_percent", precision = 3, scale = 1)
    private BigDecimal bodyFatPercent;

    @Column(nullable = false, length = 10)
    private String goal;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "bmr_kcal", nullable = false)
    private int bmrKcal;

    @Column(name = "tdee_kcal", nullable = false)
    private int tdeeKcal;

    @Column(nullable = false)
    private int kcal;

    @Column(name = "protein_g", nullable = false)
    private int proteinG;

    @Column(name = "carbs_g", nullable = false)
    private int carbsG;

    @Column(name = "fat_g", nullable = false)
    private int fatG;

    @Column(name = "water_ml", nullable = false)
    private int waterMl;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    /** Required by JPA. */
    protected DailyTargetJpaEntity() {
    }

    DailyTargetJpaEntity(UUID ownerId, String formula, BigDecimal bodyFatPercent, String goal, BigDecimal weightKg,
                         int bmrKcal, int tdeeKcal, int kcal, int proteinG, int carbsG, int fatG, int waterMl,
                         Instant calculatedAt) {
        this.ownerId = ownerId;
        this.formula = formula;
        this.bodyFatPercent = bodyFatPercent;
        this.goal = goal;
        this.weightKg = weightKg;
        this.bmrKcal = bmrKcal;
        this.tdeeKcal = tdeeKcal;
        this.kcal = kcal;
        this.proteinG = proteinG;
        this.carbsG = carbsG;
        this.fatG = fatG;
        this.waterMl = waterMl;
        this.calculatedAt = calculatedAt;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    String getFormula() {
        return formula;
    }

    BigDecimal getBodyFatPercent() {
        return bodyFatPercent;
    }

    String getGoal() {
        return goal;
    }

    BigDecimal getWeightKg() {
        return weightKg;
    }

    int getBmrKcal() {
        return bmrKcal;
    }

    int getTdeeKcal() {
        return tdeeKcal;
    }

    int getKcal() {
        return kcal;
    }

    int getProteinG() {
        return proteinG;
    }

    int getCarbsG() {
        return carbsG;
    }

    int getFatG() {
        return fatG;
    }

    int getWaterMl() {
        return waterMl;
    }

    Instant getCalculatedAt() {
        return calculatedAt;
    }
}
