package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodPortion;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipePortion;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The recipe adapter against a real PostgreSQL (FR-11): a flat table in, the Composite tree back out. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaRecipeRepositoryTest {

    private static final FoodId OATS = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000019"));
    private static final FoodId MILK = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000014"));
    private static final FoodId BANANA = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000030"));
    private static final FoodId WHEY = new FoodId(UUID.fromString("f0000000-0000-0000-0000-000000000018"));

    @Autowired
    JpaRecipeRepository recipes;

    @Autowired
    FoodRepository foods;

    @Autowired
    JdbcTemplate jdbc;

    private final ClientId owner = new ClientId(UUID.randomUUID());

    @Test
    void savesARecipeAndLoadsItBackWithTheSameMacros() {
        var porridge = porridge();
        recipes.add(porridge);

        var loaded = recipes.findById(porridge.id()).orElseThrow();

        assertThat(loaded.name()).isEqualTo("Porridge");
        assertThat(loaded.ownerId()).isEqualTo(owner);
        assertThat(loaded.macros()).isEqualTo(porridge.macros());
        assertThat(loaded.items()).extracting(item -> ((FoodPortion) item).food().name())
                .containsExactly("Oats, rolled", "Milk, semi-skimmed 1.5%", "Banana");     // in the client's order
    }

    @Test
    void rebuildsATreeOfSubRecipes() {
        var porridge = porridge();
        recipes.add(porridge);
        var bowl = Recipe.create(RecipeId.newId(), owner, "Protein breakfast bowl");
        bowl.add(new RecipePortion(porridge, Grams.of("180"))).orElseThrow();
        bowl.add(portion(WHEY, "30")).orElseThrow();
        recipes.add(bowl);
        var twoLevels = Recipe.create(RecipeId.newId(), owner, "Bowl and porridge");
        twoLevels.add(new RecipePortion(bowl, Grams.of("210"))).orElseThrow();
        twoLevels.add(new RecipePortion(porridge, Grams.of("36"))).orElseThrow();   // porridge twice in the tree
        recipes.add(twoLevels);

        var loaded = recipes.findById(twoLevels.id()).orElseThrow();

        assertThat(loaded.macros()).isEqualTo(twoLevels.macros());
        var loadedBowl = ((RecipePortion) loaded.items().getFirst()).recipe();
        assertThat(loadedBowl.macros().kcal()).isEqualByComparingTo("296.20");
        // the porridge inside the bowl and the one directly in the recipe are loaded once and shared
        assertThat(((RecipePortion) loadedBowl.items().getFirst()).recipe())
                .isSameAs(((RecipePortion) loaded.items().get(1)).recipe());
    }

    @Test
    void findsTheOwnersRecipesByName() {
        var smoothie = Recipe.create(RecipeId.newId(), owner, "Smoothie");
        smoothie.add(portion(BANANA, "120")).orElseThrow();
        recipes.add(smoothie);
        recipes.add(porridge());

        assertThat(recipes.findByOwner(owner)).extracting(Recipe::name).containsExactly("Porridge", "Smoothie");
        assertThat(recipes.findByOwner(new ClientId(UUID.randomUUID()))).isEmpty();
        assertThat(recipes.findById(RecipeId.newId())).isEmpty();
    }

    @Test
    void theDatabaseRefusesAnItemThatIsBothOrNeitherAndARecipeInsideItself() {
        var porridge = porridge();
        recipes.add(porridge);
        UUID id = porridge.id().value();

        assertThatThrownBy(() -> insertItem(id, 10, OATS.value(), id)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertItem(id, 11, null, null)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertItem(id, 12, null, id)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertItem(id, 13, UUID.randomUUID(), null))       // a food that does not exist
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dataThatLoopsEndsWithAClearErrorInsteadOfAStackOverflow() {
        // The domain never creates a loop; this simulates a broken database written by hand.
        var a = Recipe.create(RecipeId.newId(), owner, "A");
        a.add(portion(OATS, "10")).orElseThrow();
        recipes.add(a);
        var b = Recipe.create(RecipeId.newId(), owner, "B");
        b.add(new RecipePortion(a, Grams.of("10"))).orElseThrow();
        recipes.add(b);
        insertItem(a.id().value(), 1, null, b.id().value());              // A → B → A

        assertThatThrownBy(() -> recipes.findById(a.id())).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("contains itself");
    }

    private void insertItem(UUID recipeId, int line, UUID foodId, UUID subRecipeId) {
        jdbc.update("INSERT INTO nutrition.recipe_item (recipe_id, line_no, food_id, sub_recipe_id, grams) "
                + "VALUES (?, ?, ?, ?, 10)", recipeId, line, foodId, subRecipeId);
    }

    private Recipe porridge() {
        var porridge = Recipe.create(RecipeId.newId(), owner, "Porridge");
        porridge.add(portion(OATS, "40")).orElseThrow();
        porridge.add(portion(MILK, "200")).orElseThrow();
        porridge.add(portion(BANANA, "120")).orElseThrow();
        return porridge;
    }

    private FoodPortion portion(FoodId food, String grams) {
        return new FoodPortion(foods.findById(food).orElseThrow(), Grams.of(grams));
    }
}
