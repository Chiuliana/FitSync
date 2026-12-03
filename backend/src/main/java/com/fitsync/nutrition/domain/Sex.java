package com.fitsync.nutrition.domain;

/**
 * Sex, as the energy formulas use it (FR-12). Nutrition's own copy of the profile's value: modules share only their
 * {@code contracts}, so the profile reaches Nutrition as text and is translated at the border (step 9).
 */
public enum Sex {
    MALE, FEMALE
}
