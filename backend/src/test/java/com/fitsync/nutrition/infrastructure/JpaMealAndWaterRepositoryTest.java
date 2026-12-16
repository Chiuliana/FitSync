package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryId;
import com.fitsync.nutrition.domain.MealType;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The meal and water adapters against a real PostgreSQL (FR-10, FR-13). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaMealAndWaterRepositoryTest {

    private static final FoodId OATS = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000019"));
    private static final LogDate DAY = new LogDate(LocalDate.of(2026, 12, 3));
    private static final Instant MORNING = Instant.parse("2026-12-03T07:30:00Z");

    @Autowired
    JpaMealEntryRepository meals;

    @Autowired
    JpaWaterEntryRepository water;

    @Autowired
    FoodRepository foods;

    @Autowired
    JdbcTemplate jdbc;

    private final ClientId owner = new ClientId(UUID.randomUUID());

    @Test
    void savesMealsAndReadsTheClientsDayInTheOrderLogged() {
        var oats = MealEntry.ofFood(MealEntryId.newId(), owner, DAY, MealType.BREAKFAST,
                foods.findById(OATS).orElseThrow(), Grams.of("40"), MORNING);
        var pasta = MealEntry.manual(MealEntryId.newId(), owner, DAY, MealType.DINNER, "Restaurant pasta",
                Macros.of("850", "30", "110", "28"), null, MORNING.plusSeconds(36_000)).orElseThrow();
        meals.add(pasta);
        meals.add(oats);
        meals.add(MealEntry.ofFood(MealEntryId.newId(), owner, new LogDate(DAY.value().plusDays(1)),
                MealType.LUNCH, foods.findById(OATS).orElseThrow(), Grams.of("10"), MORNING));   // another day

        var day = meals.findByOwnerAndDate(owner, DAY);

        assertThat(meals.findByOwnerBetween(owner, DAY, new LogDate(DAY.value().plusDays(1)))).hasSize(3);
        assertThat(meals.findByOwnerBetween(owner, DAY, DAY)).isEqualTo(day);
        assertThat(day).extracting(MealEntry::name).containsExactly("Oats, rolled", "Restaurant pasta");
        assertThat(day.getFirst()).satisfies(found -> {
            assertThat(found.id()).isEqualTo(oats.id());
            assertThat(found.source()).isEqualTo(MealEntry.Source.FOOD);
            assertThat(found.foodId()).hasValue(OATS);
            assertThat(found.grams()).hasValue(Grams.of("40"));
            assertThat(found.macros()).isEqualTo(oats.macros());
            assertThat(found.loggedAt()).isEqualTo(MORNING);
        });
        assertThat(day.get(1).grams()).isEmpty();
        assertThat(meals.findByOwnerAndDate(new ClientId(UUID.randomUUID()), DAY)).isEmpty();
    }

    @Test
    void savesWaterAndReadsTheClientsDay() {
        water.add(WaterEntry.log(WaterEntryId.newId(), owner, DAY, 500, MORNING.plusSeconds(60)).orElseThrow());
        water.add(WaterEntry.log(WaterEntryId.newId(), owner, DAY, 250, MORNING).orElseThrow());

        assertThat(water.findByOwnerAndDate(owner, DAY)).extracting(WaterEntry::ml).containsExactly(250, 500);
        assertThat(water.findByOwnerBetween(owner, new LogDate(DAY.value().minusDays(1)), DAY))
                .extracting(WaterEntry::ml).containsExactly(250, 500);
        assertThat(water.findByOwnerAndDate(owner, new LogDate(DAY.value().minusDays(1)))).isEmpty();
    }

    @Test
    void theDatabaseRefusesEntriesThatDoNotMatchTheirSource() {
        assertThatThrownBy(() -> insertMeal("FOOD", null, null, "10"))         // a food entry without a food
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertMeal("MANUAL", OATS.value(), null, null))   // a manual entry with a food
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertMeal("FOOD", OATS.value(), null, null))  // no grams
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO nutrition.water_entry VALUES (?, ?, ?, 0, now())",
                UUID.randomUUID(), owner.value(), DAY.value())).isInstanceOf(DataIntegrityViolationException.class);
    }

    private void insertMeal(String source, UUID foodId, UUID recipeId, String grams) {
        jdbc.update("INSERT INTO nutrition.meal_entry (id, owner_id, log_date, meal_type, source, food_id, recipe_id,"
                        + " name, grams, kcal, protein_g, carbs_g, fat_g, logged_at)"
                        + " VALUES (?, ?, ?, 'LUNCH', ?, ?, ?, 'x', ?::numeric, 1, 1, 1, 1, now())",
                UUID.randomUUID(), owner.value(), DAY.value(), source, foodId, recipeId, grams);
    }
}
