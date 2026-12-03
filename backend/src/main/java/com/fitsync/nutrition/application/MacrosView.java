package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Macros;
import java.math.BigDecimal;

/** Energy in kcal, the rest in grams; shared by recipes, meals and day totals. */
public record MacrosView(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {

    static MacrosView of(Macros macros) {
        return new MacrosView(macros.kcal(), macros.proteinG(), macros.carbsG(), macros.fatG());
    }
}
