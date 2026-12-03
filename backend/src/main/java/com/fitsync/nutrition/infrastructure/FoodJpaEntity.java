package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** One row of {@code nutrition.food} (FR-10). */
@Entity
@Table(name = "food", schema = "nutrition")
class FoodJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "kcal_per_100g", nullable = false, precision = 6, scale = 2)
    private BigDecimal kcalPer100g;

    @Column(name = "protein_g_per_100g", nullable = false, precision = 5, scale = 2)
    private BigDecimal proteinPer100g;

    @Column(name = "carbs_g_per_100g", nullable = false, precision = 5, scale = 2)
    private BigDecimal carbsPer100g;

    @Column(name = "fat_g_per_100g", nullable = false, precision = 5, scale = 2)
    private BigDecimal fatPer100g;

    @Column(name = "external_id", unique = true, length = 50)
    private String externalId;

    /** Required by JPA. */
    protected FoodJpaEntity() {
    }

    FoodJpaEntity(UUID id, String name, BigDecimal kcalPer100g, BigDecimal proteinPer100g, BigDecimal carbsPer100g,
                  BigDecimal fatPer100g, String externalId) {
        this.id = id;
        this.name = name;
        this.kcalPer100g = kcalPer100g;
        this.proteinPer100g = proteinPer100g;
        this.carbsPer100g = carbsPer100g;
        this.fatPer100g = fatPer100g;
        this.externalId = externalId;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    BigDecimal getKcalPer100g() {
        return kcalPer100g;
    }

    BigDecimal getProteinPer100g() {
        return proteinPer100g;
    }

    BigDecimal getCarbsPer100g() {
        return carbsPer100g;
    }

    BigDecimal getFatPer100g() {
        return fatPer100g;
    }

    String getExternalId() {
        return externalId;
    }
}
