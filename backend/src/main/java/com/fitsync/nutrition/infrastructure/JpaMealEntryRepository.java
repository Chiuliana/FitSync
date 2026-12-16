package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryId;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.MealType;
import com.fitsync.nutrition.domain.RecipeId;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adapter: implements the domain's {@link MealEntryRepository} port with JPA and PostgreSQL (FR-10). The macros are
 * stored with each entry, so reading a day needs no food or recipe.
 */
@Component
class JpaMealEntryRepository implements MealEntryRepository {

    private final MealEntryJpaRepository jpa;

    JpaMealEntryRepository(MealEntryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void add(MealEntry entry) {
        var macros = entry.macros();
        jpa.save(new MealEntryJpaEntity(entry.id().value(), entry.ownerId().value(), entry.date().value(),
                entry.mealType().name(), entry.source().name(), entry.foodId().map(FoodId::value).orElse(null),
                entry.recipeId().map(RecipeId::value).orElse(null), entry.name(),
                entry.grams().map(Grams::value).orElse(null), macros.kcal(), macros.proteinG(), macros.carbsG(),
                macros.fatG(), entry.loggedAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MealEntry> findByOwnerAndDate(ClientId owner, LogDate date) {
        return jpa.findByOwnerIdAndLogDateOrderByLoggedAtAsc(owner.value(), date.value()).stream()
                .map(JpaMealEntryRepository::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MealEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to) {
        return jpa.findByOwnerIdAndLogDateBetweenOrderByLoggedAtAsc(owner.value(), from.value(), to.value()).stream()
                .map(JpaMealEntryRepository::toDomain)
                .toList();
    }

    private static MealEntry toDomain(MealEntryJpaEntity row) {
        return MealEntry.reconstitute(new MealEntryId(row.getId()), new ClientId(row.getOwnerId()),
                new LogDate(row.getLogDate()), MealType.valueOf(row.getMealType()),
                MealEntry.Source.valueOf(row.getSource()),
                row.getFoodId() == null ? null : new FoodId(row.getFoodId()),
                row.getRecipeId() == null ? null : new RecipeId(row.getRecipeId()), row.getName(),
                row.getGrams() == null ? null : new Grams(row.getGrams()),
                new Macros(row.getKcal(), row.getProteinG(), row.getCarbsG(), row.getFatG()), row.getLoggedAt());
    }
}
