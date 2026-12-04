package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/** Use case FR-29: the administrator adds a food to the local catalogue ({@code id == null}) or corrects one. */
public record SaveFoodCommand(UUID id, String name, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG,
                              BigDecimal fatG) implements Command<Result<FoodView>> {
}
