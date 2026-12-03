package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.sharedkernel.Result;
import java.util.List;

/**
 * Finds foods by name in the catalogue (FR-10). Step 2 adds Open Food Facts behind the same use case, so the client
 * keeps calling one endpoint.
 */
public final class SearchFoodsHandler {

    /** Enough to fill a phone screen; the client types more letters to narrow the list. */
    public static final int MAX_RESULTS = 20;

    private final FoodRepository foods;

    public SearchFoodsHandler(FoodRepository foods) {
        this.foods = foods;
    }

    public Result<List<FoodView>> handle(SearchFoodsQuery query) {
        return FoodSearch.parse(query.query())
                .map(search -> foods.search(search, MAX_RESULTS).stream().map(FoodView::of).toList());
    }
}
