package com.fitsync.nutrition.domain;

import java.math.BigDecimal;

/**
 * How active the client is, as a multiplier of the energy burned at rest (FR-12). The factors are the standard
 * ones used with the BMR formulas (McArdle, Katch and Katch, <i>Exercise Physiology</i>): a desk job with no training
 * burns about 1.2 times the BMR, hard daily training about 1.9 times. Nutrition's own copy of the profile's value,
 * like {@link Sex}.
 */
public enum ActivityLevel {
    /** Desk job, little or no exercise. */
    SEDENTARY("1.2"),
    /** Exercise 1–3 days a week. */
    LIGHT("1.375"),
    /** Exercise 3–5 days a week. */
    MODERATE("1.55"),
    /** Hard exercise 6–7 days a week. */
    ACTIVE("1.725"),
    /** Hard daily exercise and a physical job. */
    VERY_ACTIVE("1.9");

    private final BigDecimal multiplier;

    ActivityLevel(String multiplier) {
        this.multiplier = new BigDecimal(multiplier);
    }

    public BigDecimal multiplier() {
        return multiplier;
    }
}
