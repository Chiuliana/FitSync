package com.fitsync.reporting.infrastructure;

import com.fitsync.nutrition.contracts.NutritionDaySummary;
import com.fitsync.nutrition.contracts.NutritionDays;
import com.fitsync.reporting.domain.NutritionDay;
import com.fitsync.reporting.domain.NutritionLog;
import com.fitsync.reporting.domain.Period;
import com.fitsync.reporting.domain.UserId;
import java.time.LocalDate;
import java.util.List;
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
        return toDomain(days.day(client.value(), date));
    }

    @Override
    public List<NutritionDay> daysIn(UserId client, Period period) {
        return days.days(client.value(), period.from(), period.to()).stream()
                .map(ReportingNutritionLog::toDomain)
                .toList();
    }

    private static NutritionDay toDomain(NutritionDaySummary day) {
        return new NutritionDay(day.date(), day.meals(), day.kcal(), day.proteinG(), day.carbsG(), day.fatG(),
                day.waterMl(), day.targetKcal(), day.targetWaterMl());
    }
}
