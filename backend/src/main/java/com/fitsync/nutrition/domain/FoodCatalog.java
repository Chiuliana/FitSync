package com.fitsync.nutrition.domain;

import java.util.List;

/**
 * Port: an <b>external</b> food database, asked in FitSync's own words (FR-10; specification, section 8, pattern 7).
 * <p>
 * The domain says "find foods by name" and expects {@link Food}s; how a particular database is called and what its
 * answers look like is the adapter's business ({@code OpenFoodFactsAdapter}). Another database, or a fake in tests,
 * is another implementation of this interface.
 * <p>
 * An external database may be slow or down. That must never break logging a meal, so an implementation returns an
 * empty list instead of throwing: the client still gets the local results.
 */
public interface FoodCatalog {

    /**
     * Foods whose name matches the search, at most {@code limit} of them, each with a <b>new</b> id and its
     * {@link Food#externalId() external id}. Products with missing or impossible values are left out.
     */
    List<Food> search(FoodSearch search, int limit);
}
