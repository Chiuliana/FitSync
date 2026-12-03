package com.fitsync.nutrition.web;

import com.fitsync.nutrition.application.GetNutritionDayHandler;
import com.fitsync.nutrition.application.GetNutritionDayQuery;
import com.fitsync.nutrition.application.LogMealCommand;
import com.fitsync.nutrition.application.LogWaterCommand;
import com.fitsync.nutrition.application.MealView;
import com.fitsync.nutrition.application.NutritionDayView;
import com.fitsync.nutrition.application.WaterView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Daily logging of meals (FR-10) and water (FR-13), and the day that adds them up; for clients only (specification,
 * section 10: {@code POST /meals}, {@code POST /water}). The client is the {@code sub} of the verified token (NFR-02).
 */
@RestController
@PreAuthorize("hasRole('CLIENT')")
class NutritionLogController {

    /**
     * Exactly one of: {@code foodId} + {@code grams}, {@code recipeId} + {@code grams}, or {@code manual} (with
     * optional {@code grams}). {@code date} is the client's local day, e.g. {@code "2026-12-03"}.
     */
    record LogMealRequest(LocalDate date, String mealType, UUID foodId, UUID recipeId, BigDecimal grams,
                          ManualRequest manual) {
    }

    /** The macros of the whole amount eaten, not per 100 g. */
    record ManualRequest(String name, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
    }

    record LogWaterRequest(LocalDate date, Integer ml) {
    }

    private final CommandDispatcher commands;
    private final GetNutritionDayHandler getDay;

    NutritionLogController(CommandDispatcher commands, GetNutritionDayHandler getDay) {
        this.commands = commands;
        this.getDay = getDay;
    }

    /** {@code POST /api/v1/meals}: logs a meal and answers with its macros. */
    @PostMapping("/api/v1/meals")
    ResponseEntity<?> logMeal(@AuthenticationPrincipal Jwt token, @RequestBody LogMealRequest request) {
        var manual = request.manual() == null ? null : new LogMealCommand.Manual(request.manual().name(),
                request.manual().kcal(), request.manual().proteinG(), request.manual().carbsG(),
                request.manual().fatG());
        var command = new LogMealCommand(clientId(token), request.date(), request.mealType(), request.foodId(),
                request.recipeId(), request.grams(), manual);
        return switch (commands.dispatch(command)) {
            case Result.Success<MealView>(MealView meal) -> ResponseEntity.status(HttpStatus.CREATED).body(meal);
            case Result.Failure<MealView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }

    /** {@code POST /api/v1/water}: logs a drink of water. */
    @PostMapping("/api/v1/water")
    ResponseEntity<?> logWater(@AuthenticationPrincipal Jwt token, @RequestBody LogWaterRequest request) {
        return switch (commands.dispatch(new LogWaterCommand(clientId(token), request.date(), request.ml()))) {
            case Result.Success<WaterView>(WaterView water) -> ResponseEntity.status(HttpStatus.CREATED).body(water);
            case Result.Failure<WaterView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/nutrition/days/2026-12-03}: what the client ate and drank that day, with totals. */
    @GetMapping("/api/v1/nutrition/days/{date}")
    NutritionDayView day(@AuthenticationPrincipal Jwt token,
                         @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return getDay.handle(new GetNutritionDayQuery(clientId(token), date));
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
