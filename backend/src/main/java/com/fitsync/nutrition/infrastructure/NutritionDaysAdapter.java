package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.application.GetNutritionDayHandler;
import com.fitsync.nutrition.application.GetNutritionDayQuery;
import com.fitsync.nutrition.application.GetNutritionDaysQuery;
import com.fitsync.nutrition.application.NutritionDayView;
import com.fitsync.nutrition.contracts.NutritionDaySummary;
import com.fitsync.nutrition.contracts.NutritionDays;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements the public {@link NutritionDays} contract with the module's own day use case (FR-10, FR-13). */
@Component
class NutritionDaysAdapter implements NutritionDays {

    private final GetNutritionDayHandler days;

    NutritionDaysAdapter(GetNutritionDayHandler days) {
        this.days = days;
    }

    @Override
    public NutritionDaySummary day(UUID clientId, LocalDate date) {
        return summary(days.handle(new GetNutritionDayQuery(clientId, date)));
    }

    @Override
    public List<NutritionDaySummary> days(UUID clientId, LocalDate from, LocalDate to) {
        return days.handle(new GetNutritionDaysQuery(clientId, from, to)).stream()
                .map(NutritionDaysAdapter::summary)
                .toList();
    }

    private static NutritionDaySummary summary(NutritionDayView day) {
        var target = day.target();
        return new NutritionDaySummary(day.date(), day.meals().size(), day.total().kcal(), day.total().proteinG(),
                day.total().carbsG(), day.total().fatG(), day.waterMl(), target == null ? null : target.kcal(),
                target == null ? null : target.waterMl());
    }
}
