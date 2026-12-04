package com.fitsync.nutrition.web;

import com.fitsync.nutrition.application.FoodView;
import com.fitsync.nutrition.application.SaveFoodCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-29: the administrator's food catalogue; values per 100 g. Everyone searches it through {@code /foods}. */
@RestController
@RequestMapping("/api/v1/admin/foods")
@PreAuthorize("hasRole('ADMIN')")
class AdminFoodController {

    record FoodRequest(String name, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
    }

    private final CommandDispatcher commands;

    AdminFoodController(CommandDispatcher commands) {
        this.commands = commands;
    }

    @PostMapping
    ResponseEntity<?> add(@RequestBody FoodRequest request) {
        return answer(save(null, request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> change(@PathVariable UUID id, @RequestBody FoodRequest request) {
        return answer(save(id, request), HttpStatus.OK);
    }

    private Result<FoodView> save(UUID id, FoodRequest request) {
        return commands.dispatch(new SaveFoodCommand(id, request.name(), request.kcal(), request.proteinG(),
                request.carbsG(), request.fatG()));
    }

    private static ResponseEntity<?> answer(Result<FoodView> result, HttpStatus success) {
        return switch (result) {
            case Result.Success<FoodView>(FoodView view) -> ResponseEntity.status(success).body(view);
            // here an unknown id is the resource itself (404); in a recipe it is a bad reference (400)
            case Result.Failure<FoodView>(DomainError error) when error.code().equals("nutrition.food.not-found") ->
                    NutritionProblems.toResponse(error, HttpStatus.NOT_FOUND);
            case Result.Failure<FoodView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }
}
