package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Use case FR-10: a client logs something they ate. Exactly one of: a {@code foodId} with grams, a {@code recipeId}
 * (one of the client's recipes) with grams, or a {@code manual} entry. {@code clientId} comes from the access token
 * (NFR-02); {@code date} is the client's local day.
 */
public record LogMealCommand(UUID clientId, LocalDate date, String mealType, UUID foodId, UUID recipeId,
                             BigDecimal grams, Manual manual) implements Command<Result<MealView>> {

    /** A meal typed in by hand: the macros of the whole amount eaten. */
    public record Manual(String name, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
    }
}
