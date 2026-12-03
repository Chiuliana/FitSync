package com.fitsync.nutrition.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code nutrition.recipe}; used only by {@link JpaRecipeRepository}. */
interface RecipeJpaRepository extends JpaRepository<RecipeJpaEntity, UUID> {

    List<RecipeJpaEntity> findByOwnerIdOrderByNameAsc(UUID ownerId);
}
