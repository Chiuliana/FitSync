package com.fitsync.nutrition.web;

import com.fitsync.nutrition.application.FoodView;
import com.fitsync.nutrition.application.SearchFoodsHandler;
import com.fitsync.nutrition.application.SearchFoodsQuery;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The food catalogue (FR-10), searchable by every logged-in user (specification, section 10). */
@RestController
@RequestMapping("/api/v1/foods")
class FoodController {

    private final SearchFoodsHandler searchFoods;

    FoodController(SearchFoodsHandler searchFoods) {
        this.searchFoods = searchFoods;
    }

    /** {@code GET /api/v1/foods?query=oat}: at most 20 foods, values per 100 g. */
    @GetMapping
    ResponseEntity<?> search(@RequestParam(required = false) String query) {
        return switch (searchFoods.handle(new SearchFoodsQuery(query))) {
            case Result.Success<List<FoodView>>(List<FoodView> foods) -> ResponseEntity.ok(foods);
            case Result.Failure<List<FoodView>>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }
}
