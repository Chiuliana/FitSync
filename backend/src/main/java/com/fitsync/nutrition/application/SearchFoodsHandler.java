package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.stream.Stream;

/**
 * Finds foods by name (FR-10): first in FitSync's own catalogue, then, when that finds only a few, in the external
 * food database behind the {@link FoodCatalog} port (Adapter pattern).
 * <p>
 * The external database is asked only when the local catalogue finds fewer than {@value #ASK_EXTERNAL_BELOW} foods:
 * Open Food Facts allows about 10 searches a minute, and most searches for everyday foods are answered locally.
 * <p>
 * This handler only reads. External results are <b>saved</b> by a command of their own, {@link ImportFoodsCommand}, so
 * the write goes through the dispatcher like every other one, in a short transaction that does not include the call to
 * the external database. The client gets a FitSync id it can log a meal with, the values stay the same even if the
 * external product changes later, and the next search for the same food is answered locally.
 */
public final class SearchFoodsHandler {

    /** Enough to fill a phone screen; the client types more letters to narrow the list. */
    public static final int MAX_RESULTS = 20;

    /** Below this many local results, the external database is asked too. */
    public static final int ASK_EXTERNAL_BELOW = 5;

    private final FoodRepository foods;
    private final FoodCatalog external;
    private final CommandDispatcher commands;

    public SearchFoodsHandler(FoodRepository foods, FoodCatalog external, CommandDispatcher commands) {
        this.foods = foods;
        this.external = external;
        this.commands = commands;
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
        if (found.isEmpty()) {
            return local;
        }
        List<Food> stored = commands.dispatch(new ImportFoodsCommand(found));
        return Stream.concat(local.stream(), stored.stream())
                .distinct()                                 // entities are equal when their ids are equal
                .toList();
    }
}
