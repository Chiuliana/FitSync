package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.sharedkernel.Command;
import java.util.List;

/**
 * Keeps foods found in the external catalogue as FitSync's own (FR-10). Answers with the stored foods, in the same
 * order and each product once; one stored earlier comes back with the id it already has.
 */
public record ImportFoodsCommand(List<Food> found) implements Command<List<Food>> {

    public ImportFoodsCommand {
        found = List.copyOf(found);
    }
}
