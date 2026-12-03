package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link FoodRepository} port with JPA and PostgreSQL (FR-10). */
@Component
class JpaFoodRepository implements FoodRepository {

    private final FoodJpaRepository jpa;

    JpaFoodRepository(FoodJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Food> search(FoodSearch search, int limit) {
        String text = escapeLike(search.text().toLowerCase(Locale.ROOT));
        return jpa.search("%" + text + "%", text + "%", Limit.of(limit)).stream()
                .map(JpaFoodRepository::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Food> findById(FoodId id) {
        return jpa.findById(id.value()).map(JpaFoodRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Food> findByExternalIds(Collection<String> externalIds) {
        if (externalIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByExternalIdIn(externalIds).stream().map(JpaFoodRepository::toDomain).toList();
    }

    @Override
    @Transactional
    public void add(Food food) {
        var per100g = food.per100g();
        jpa.save(new FoodJpaEntity(food.id().value(), food.name(), per100g.kcal(), per100g.proteinG(),
                per100g.carbsG(), per100g.fatG(), food.externalId().orElse(null)));
    }

    /**
     * In LIKE, {@code %} and {@code _} are wildcards: without escaping, a search for "100%" would match every name
     * containing "100". The backslash is escaped first, so it cannot cancel the other escapes.
     */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Food toDomain(FoodJpaEntity entity) {
        return Food.reconstitute(new FoodId(entity.getId()), entity.getName(),
                new Macros(entity.getKcalPer100g(), entity.getProteinPer100g(), entity.getCarbsPer100g(),
                        entity.getFatPer100g()),
                entity.getExternalId());
    }
}
