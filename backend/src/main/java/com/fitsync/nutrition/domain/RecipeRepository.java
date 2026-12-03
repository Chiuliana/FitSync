package com.fitsync.nutrition.domain;

import java.util.List;
import java.util.Optional;

/** Port: where recipes are kept (FR-11). A recipe is always loaded with its whole tree: foods and sub-recipes. */
public interface RecipeRepository {

    Optional<Recipe> findById(RecipeId id);

    /** The client's recipes, by name. */
    List<Recipe> findByOwner(ClientId owner);

    /** Inserts a new recipe; its sub-recipes must be saved already. */
    void add(Recipe recipe);
}
