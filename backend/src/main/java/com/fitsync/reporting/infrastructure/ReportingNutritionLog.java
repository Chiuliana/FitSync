package com.fitsync.reporting.infrastructure;

import com.fitsync.nutrition.contracts.NutritionDays;
import com.fitsync.reporting.domain.NutritionDay;
import com.fitsync.reporting.domain.NutritionLog;
import com.fitsync.reporting.domain.UserId;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** Implements {@link NutritionLog} with Nutrition's public {@code NutritionDays} contract. */
@Component
class ReportingNutritionLog implements NutritionLog {

    private final NutritionDays days;

    ReportingNutritionLog(NutritionDays days) {
        this.days = days;
    }

    @Override
    public NutritionDay day(UserId client, LocalDate date) {
        var day = days.day(client.value(), date);
        return new NutritionDay(day.date(), day.meals(), day.kcal(), day.proteinG(), day.carbsG(), day.fatG(),
                day.waterMl(), day.targetKcal(), day.targetWaterMl());
    }
}
