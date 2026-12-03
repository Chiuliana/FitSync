package com.fitsync.nutrition.application;

import java.util.UUID;

/** Query FR-11: one of the client's recipes, with its computed macros. */
public record GetRecipeQuery(UUID clientId, UUID recipeId) {
}
