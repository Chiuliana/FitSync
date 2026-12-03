package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.MealType;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Adds up one of the client's days (FR-10, FR-13). Only the client's own entries are read (NFR-02). */
public final class GetNutritionDayHandler {

    private final MealEntryRepository meals;
    private final WaterEntryRepository water;
    private final DailyTargetRepository targets;

    public GetNutritionDayHandler(MealEntryRepository meals, WaterEntryRepository water,
                                  DailyTargetRepository targets) {
        this.meals = meals;
        this.water = water;
        this.targets = targets;
    }

    public NutritionDayView handle(GetNutritionDayQuery query) {
        var owner = new ClientId(query.clientId());
        var date = new LogDate(Objects.requireNonNull(query.date(), "date must not be null"));
        var entries = meals.findByOwnerAndDate(owner, date).stream()
                .sorted(Comparator.comparing(MealEntry::mealType).thenComparing(MealEntry::loggedAt))
                .toList();
        var drinks = water.findByOwnerAndDate(owner, date);

        Map<String, MacrosView> byMealType = new LinkedHashMap<>();
        for (var type : MealType.values()) {
            byMealType.put(type.name(), MacrosView.of(entries.stream().filter(entry -> entry.mealType() == type)
                    .map(MealEntry::macros).reduce(Macros.ZERO, Macros::plus)));
        }
        var total = entries.stream().map(MealEntry::macros).reduce(Macros.ZERO, Macros::plus);
        int waterMl = drinks.stream().mapToInt(WaterEntry::ml).sum();
        var target = targets.findByOwner(owner).map(daily -> {
            var goal = daily.target();
            int eatenKcal = total.kcal().setScale(0, RoundingMode.HALF_UP).intValueExact();
            return new NutritionDayView.TargetView(goal.kcal(), goal.proteinG(), goal.carbsG(), goal.fatG(),
                    daily.waterMl(), goal.kcal() - eatenKcal, daily.waterMl() - waterMl);
        }).orElse(null);
        return new NutritionDayView(date.value(), MacrosView.of(total), byMealType,
                entries.stream().map(MealView::of).toList(), waterMl,
                drinks.stream().map(WaterView::of).toList(), target);
    }
}
