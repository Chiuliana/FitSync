package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.MealType;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Adds up one of the client's days, or several in a row (FR-10, FR-13). Only the client's own entries are read (NFR-02). */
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
        return view(date.value(), meals.findByOwnerAndDate(owner, date), water.findByOwnerAndDate(owner, date),
                targets.findByOwner(owner));
    }

    /** Every day of the period, the oldest first, with zeros when nothing was logged. Reads each table once. */
    public List<NutritionDayView> handle(GetNutritionDaysQuery query) {
        var owner = new ClientId(query.clientId());
        var from = new LogDate(query.from());
        var to = new LogDate(query.to());
        var entries = meals.findByOwnerBetween(owner, from, to).stream().collect(Collectors.groupingBy(MealEntry::date));
        var drinks = water.findByOwnerBetween(owner, from, to).stream().collect(Collectors.groupingBy(WaterEntry::date));
        var target = targets.findByOwner(owner);
        return query.from().datesUntil(query.to().plusDays(1))
                .map(LogDate::new)
                .map(day -> view(day.value(), entries.getOrDefault(day, List.of()), drinks.getOrDefault(day, List.of()),
                        target))
                .toList();
    }

    private static NutritionDayView view(LocalDate date, List<MealEntry> logged, List<WaterEntry> drinks,
                                         Optional<DailyTarget> dailyTarget) {
        var entries = logged.stream()
                .sorted(Comparator.comparing(MealEntry::mealType).thenComparing(MealEntry::loggedAt))
                .toList();

        Map<String, MacrosView> byMealType = new LinkedHashMap<>();
        for (var type : MealType.values()) {
            byMealType.put(type.name(), MacrosView.of(entries.stream().filter(entry -> entry.mealType() == type)
                    .map(MealEntry::macros).reduce(Macros.ZERO, Macros::plus)));
        }
        var total = entries.stream().map(MealEntry::macros).reduce(Macros.ZERO, Macros::plus);
        int waterMl = drinks.stream().mapToInt(WaterEntry::ml).sum();
        var target = dailyTarget.map(daily -> {
            var goal = daily.target();
            int eatenKcal = DailyTarget.wholeKcal(total.kcal());
            return new NutritionDayView.TargetView(goal.kcal(), goal.proteinG(), goal.carbsG(), goal.fatG(),
                    daily.waterMl(), goal.kcal() - eatenKcal, daily.waterMl() - waterMl);
        }).orElse(null);
        return new NutritionDayView(date, MacrosView.of(total), byMealType,
                entries.stream().map(MealView::of).toList(), waterMl,
                drinks.stream().map(WaterView::of).toList(), target);
    }
}
