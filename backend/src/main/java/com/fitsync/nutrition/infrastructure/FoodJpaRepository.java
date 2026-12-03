package com.fitsync.nutrition.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface FoodJpaRepository extends JpaRepository<FoodJpaEntity, UUID> {

    /**
     * Names containing the pattern, ignoring case: those that start with it first ("Egg" before "Boiled egg"), then
     * by name. {@code contains} and {@code startsWith} are LIKE patterns already escaped by the caller.
     */
    @Query("""
            SELECT f FROM FoodJpaEntity f
            WHERE LOWER(f.name) LIKE :contains ESCAPE '\\'
            ORDER BY CASE WHEN LOWER(f.name) LIKE :startsWith ESCAPE '\\' THEN 0 ELSE 1 END, f.name""")
    List<FoodJpaEntity> search(@Param("contains") String contains, @Param("startsWith") String startsWith,
                               Limit limit);

    List<FoodJpaEntity> findByExternalIdIn(Collection<String> externalIds);
}
