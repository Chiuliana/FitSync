package com.fitsync.nutrition.web;

import com.fitsync.nutrition.application.CreateRecipeCommand;
import com.fitsync.nutrition.application.GetRecipeHandler;
import com.fitsync.nutrition.application.GetRecipeQuery;
import com.fitsync.nutrition.application.RecipeView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A client's recipes (FR-11), for clients only (specification, section 10). The owner is always the {@code sub} of
 * the verified access token, so a client sees and uses only their own recipes (NFR-02).
 */
@RestController
@RequestMapping("/api/v1/recipes")
@PreAuthorize("hasRole('CLIENT')")
class RecipeController {

    /** {@code items}: each has a {@code foodId} or a {@code recipeId} (one of the client's recipes), and grams. */
    record CreateRecipeRequest(String name, List<ItemRequest> items) {
    }

    record ItemRequest(UUID foodId, UUID recipeId, BigDecimal grams) {
    }

    private final CommandDispatcher commands;
    private final GetRecipeHandler getRecipe;

    RecipeController(CommandDispatcher commands, GetRecipeHandler getRecipe) {
        this.commands = commands;
        this.getRecipe = getRecipe;
    }

    /** {@code POST /api/v1/recipes}: creates a recipe and answers with its computed macros. */
    @PostMapping
    ResponseEntity<?> create(@AuthenticationPrincipal Jwt token, @RequestBody CreateRecipeRequest request) {
        var items = request.items() == null ? null : request.items().stream()
                .map(item -> item == null ? null : new CreateRecipeCommand.Item(item.foodId(), item.recipeId(),
                        item.grams()))
                .toList();
        return switch (commands.dispatch(new CreateRecipeCommand(clientId(token), request.name(), items))) {
            case Result.Success<RecipeView>(RecipeView recipe) ->
                    ResponseEntity.created(URI.create("/api/v1/recipes/" + recipe.id())).body(recipe);
            case Result.Failure<RecipeView>(DomainError error) -> NutritionProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/recipes}: the client's recipes, by name. */
    @GetMapping
    List<RecipeView> list(@AuthenticationPrincipal Jwt token) {
        return getRecipe.list(clientId(token));
    }

    /** {@code GET /api/v1/recipes/{id}}: one of the client's recipes; another client's recipe is "not found". */
    @GetMapping("/{id}")
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return switch (getRecipe.handle(new GetRecipeQuery(clientId(token), id))) {
            case Result.Success<RecipeView>(RecipeView recipe) -> ResponseEntity.ok(recipe);
            case Result.Failure<RecipeView>(DomainError error) ->
                    NutritionProblems.toResponse(error, HttpStatus.NOT_FOUND);
        };
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
