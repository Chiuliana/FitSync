package com.fitsync.nutrition.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Port: the foods FitSync knows (FR-10). */
public interface FoodRepository {

    /**
     * Foods whose name contains the searched text, ignoring case, at most {@code limit} of them: names that start with the
     * text first, then the others, each group by name.
     */
    List<Food> search(FoodSearch search, int limit);

    Optional<Food> findById(FoodId id);

    /** The stored foods among these external ids; ids not stored yet are simply missing from the list. */
    List<Food> findByExternalIds(Collection<String> externalIds);

    /** Inserts a new food. */
    void add(Food food);
}
