package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.sharedkernel.Result;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds foods by name (FR-10): first in FitSync's own catalogue, then, when that finds only a few, in the external
 * food database behind the {@link FoodCatalog} port (Adapter pattern).
 * <p>
 * The external database is asked only when the local catalogue finds fewer than {@value #ASK_EXTERNAL_BELOW} foods:
 * Open Food Facts allows about 10 searches a minute, and most searches for everyday foods are answered locally.
 * <p>
 * External results are <b>saved</b> in the local catalogue before they are returned. The client gets a FitSync id it
 * can log a meal with, the values stay the same even if the external product changes later, and the next search for
 * the same food is answered locally, without another external call. A product already saved (same external id) is
 * not saved twice.
 */
public final class SearchFoodsHandler {

    /** Enough to fill a phone screen; the client types more letters to narrow the list. */
    public static final int MAX_RESULTS = 20;

    /** Below this many local results, the external database is asked too. */
    public static final int ASK_EXTERNAL_BELOW = 5;

    private final FoodRepository foods;
    private final FoodCatalog external;

    public SearchFoodsHandler(FoodRepository foods, FoodCatalog external) {
        this.foods = foods;
        this.external = external;
    }

    public Result<List<FoodView>> handle(SearchFoodsQuery query) {
        return FoodSearch.parse(query.query()).map(search -> find(search).stream().map(FoodView::of).toList());
    }

    private List<Food> find(FoodSearch search) {
        List<Food> local = foods.search(search, MAX_RESULTS);
        if (local.size() >= ASK_EXTERNAL_BELOW) {
            return local;
        }
        List<Food> found = external.search(search, MAX_RESULTS - local.size());
        Map<String, Food> savedByExternalId = new HashMap<>();
        foods.findByExternalIds(found.stream().map(SearchFoodsHandler::externalIdOf).toList())
                .forEach(food -> savedByExternalId.put(externalIdOf(food), food));

        List<Food> results = new ArrayList<>(local);
        for (Food food : found) {
            Food stored = savedByExternalId.computeIfAbsent(externalIdOf(food), externalId -> {
                foods.add(food);
                return food;
            });
            if (!results.contains(stored)) {    // entities are equal when their ids are equal
                results.add(stored);
            }
        }
        return results;
    }

    private static String externalIdOf(Food food) {
        return food.externalId().orElseThrow(
                () -> new IllegalStateException("A food from the external catalogue has no external id: " + food.id()));
    }
}
