package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The food catalogue adapter against a real PostgreSQL, with the seeded foods (FR-10). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaFoodRepositoryTest {

    private static final FoodId OATS = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000019"));

    @Autowired
    JpaFoodRepository foods;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void theSeedLoadsTheLocalCatalogueIntoTheNutritionSchema() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM nutrition.food WHERE external_id IS NULL",
                Integer.class)).isEqualTo(52);
        assertThat(jdbc.queryForList("SELECT version FROM nutrition.flyway_schema_history WHERE type = 'SQL'",
                String.class)).contains("1", "2");
    }

    @Test
    void findsAFoodByIdWithItsValuesPer100g() {
        Food oats = foods.findById(OATS).orElseThrow();

        assertThat(oats.name()).isEqualTo("Oats, rolled");
        assertThat(oats.per100g()).isEqualTo(Macros.of("379", "13.2", "67.7", "6.5"));
        assertThat(oats.externalId()).isEmpty();
        assertThat(foods.findById(FoodId.newId())).isEmpty();
    }

    @Test
    void searchIgnoresCaseAndPutsNamesThatStartWithTheTextFirst() {
        // "Egg, whole, raw" and "Egg white, raw" start with "egg"; no other seeded name contains it.
        assertThat(foods.search(new FoodSearch("EGG"), 20)).extracting(Food::name)
                .containsExactly("Egg white, raw", "Egg, whole, raw");
        // No name starts with "rice", so the three that contain it come by name.
        assertThat(foods.search(new FoodSearch("rice"), 20)).extracting(Food::name)
                .containsExactly("Brown rice, cooked", "White rice, cooked", "White rice, raw");
    }

    @Test
    void aNameStartingWithTheTextComesBeforeOneOnlyContainingIt() {
        assertThat(foods.search(new FoodSearch("milk"), 20)).extracting(Food::name)
                .containsExactly("Milk, semi-skimmed 1.5%", "Milk, whole 3.5%");
        assertThat(foods.search(new FoodSearch("bread"), 20)).extracting(Food::name)
                .containsExactly("White bread", "Wholemeal bread");
        assertThat(foods.search(new FoodSearch("ch"), 20)).extracting(Food::name)
                .startsWith("Cheddar cheese", "Chicken breast, cooked", "Chicken breast, raw", "Chickpeas, cooked")
                .endsWith("Cottage cheese, low fat", "Dark chocolate 70%", "Spinach, raw");
    }

    @Test
    void wildcardCharactersAreSearchedLiterally() {
        // Without escaping, "1%" would mean "a 1 followed by anything" and match "Milk, semi-skimmed 1.5%".
        assertThat(foods.search(new FoodSearch("1%"), 20)).isEmpty();
        assertThat(foods.search(new FoodSearch("5% fat"), 20)).extracting(Food::name)
                .containsExactly("Beef mince 5% fat, raw");
        assertThat(foods.search(new FoodSearch("a_"), 20)).isEmpty();          // "a" + any character, unescaped
        assertThat(JpaFoodRepository.escapeLike("a\\b%c_d")).isEqualTo("a\\\\b\\%c\\_d");
    }

    @Test
    void addsAnExternalFoodAndFindsItByItsExternalId() {
        String barcode = "test-" + UUID.randomUUID().toString().substring(0, 8);
        var skyr = Food.external(FoodId.newId(), "Skyr natural (Arla)", Macros.of("63", "11", "3.96", "0.2"), barcode);

        foods.add(skyr);

        assertThat(foods.findByExternalIds(List.of(barcode, "not-stored"))).singleElement().satisfies(found -> {
            assertThat(found.id()).isEqualTo(skyr.id());
            assertThat(found.per100g()).isEqualTo(skyr.per100g());
            assertThat(found.externalId()).hasValue(barcode);
        });
        assertThat(foods.search(new FoodSearch("skyr natural"), 20)).extracting(Food::id).contains(skyr.id());
        assertThat(foods.findByExternalIds(List.of())).isEmpty();
    }

    @Test
    void theDatabaseStoresEachExternalProductOnlyOnce() {
        String barcode = "test-" + UUID.randomUUID().toString().substring(0, 8);
        foods.add(Food.external(FoodId.newId(), "Skyr", Macros.of("63", "11", "4", "0.2"), barcode));

        assertThatThrownBy(() -> foods.add(Food.external(FoodId.newId(), "Skyr again", Macros.of("63", "11", "4", "0.2"),
                barcode))).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void searchReturnsAtMostTheLimit() {
        assertThat(foods.search(new FoodSearch("ra"), 3)).hasSize(3);
    }
}
