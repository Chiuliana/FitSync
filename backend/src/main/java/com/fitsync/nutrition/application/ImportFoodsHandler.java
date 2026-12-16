package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.sharedkernel.CommandHandler;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores the external foods that are not in the local catalogue yet (FR-10), all in one transaction. A product is
 * recognised by its external id. If two searches import the same product at once, the dispatcher runs the second
 * command again and it finds the product stored.
 */
public final class ImportFoodsHandler implements CommandHandler<ImportFoodsCommand, List<Food>> {

    private final FoodRepository foods;

    public ImportFoodsHandler(FoodRepository foods) {
        this.foods = foods;
    }

    @Override
    public Class<ImportFoodsCommand> commandType() {
        return ImportFoodsCommand.class;
    }

    @Override
    public List<Food> handle(ImportFoodsCommand command) {
        Map<String, Food> known = new LinkedHashMap<>();
        foods.findByExternalIds(command.found().stream().map(ImportFoodsHandler::externalIdOf).toList())
                .forEach(food -> known.put(externalIdOf(food), food));
        return command.found().stream()
                .map(food -> known.computeIfAbsent(externalIdOf(food), externalId -> {
                    foods.add(food);
                    return food;
                }))
                .distinct()                                 // entities are equal when their ids are equal
                .toList();
    }

    private static String externalIdOf(Food food) {
        return food.externalId().orElseThrow(
                () -> new IllegalStateException("A food from the external catalogue has no external id: " + food.id()));
    }
}
