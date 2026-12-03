package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One row of {@code nutrition.recipe} with its items (FR-11). The items reference foods and sub-recipes by id only;
 * {@link JpaRecipeRepository} turns the ids back into the domain's tree.
 */
@Entity
@Table(name = "recipe", schema = "nutrition")
class RecipeJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 100)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "recipe_item", schema = "nutrition", joinColumns = @JoinColumn(name = "recipe_id"))
    @OrderColumn(name = "line_no")
    private List<RecipeItemEmbeddable> items = new ArrayList<>();

    /** Required by JPA. */
    protected RecipeJpaEntity() {
    }

    RecipeJpaEntity(UUID id, UUID ownerId, String name, List<RecipeItemEmbeddable> items) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.items = new ArrayList<>(items);
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    String getName() {
        return name;
    }

    List<RecipeItemEmbeddable> getItems() {
        return items;
    }
}
