package com.fitsync.nutrition.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** FR-10: searching the local catalogue first and the external one (behind the Adapter's port) only when needed. */
class SearchFoodsHandlerTest {

    private static final Macros SOME = Macros.of("100", "10", "10", "1");
    private static final Food OATS = Food.local(FoodId.newId(), "Oats, rolled", Macros.of("379", "13.2", "67.7", "6.5"));

    private final InMemoryFoodRepository foods = new InMemoryFoodRepository();
    private final FakeFoodCatalog external = new FakeFoodCatalog();
    private final List<Command<?>> dispatched = new ArrayList<>();
    private final CommandDispatcher commands = new CommandDispatcher() {
        @Override
        @SuppressWarnings("unchecked")
        public <R> R dispatch(Command<R> command) {
            dispatched.add(command);
            return (R) new ImportFoodsHandler(foods).handle((ImportFoodsCommand) command);
        }
    };
    private final SearchFoodsHandler handler = new SearchFoodsHandler(foods, external, commands);

    @Test
    void returnsTheFoundFoodsWithTheirValuesPer100g() {
        foods.stored.add(OATS);

        var result = handler.handle(new SearchFoodsQuery(" oat ")).orElseThrow();

        assertThat(result).containsExactly(new FoodView(OATS.id().value(), "Oats, rolled", new BigDecimal("379.00"),
                new BigDecimal("13.20"), new BigDecimal("67.70"), new BigDecimal("6.50")));
    }

    @Test
    void anInvalidSearchIsRefusedBeforeAskingAnyCatalogue() {
        assertThat(handler.handle(new SearchFoodsQuery("o")))
                .isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThat(foods.searches).isEmpty();
        assertThat(external.searches).isEmpty();
    }

    @Test
    void enoughLocalResultsMeanNoExternalCall() {
        IntStream.range(0, SearchFoodsHandler.ASK_EXTERNAL_BELOW)
                .forEach(i -> foods.stored.add(Food.local(FoodId.newId(), "Rice " + i, SOME)));

        assertThat(handler.handle(new SearchFoodsQuery("rice")).orElseThrow()).hasSize(5);
        assertThat(external.searches).isEmpty();
        assertThat(dispatched).isEmpty();                                 // only read
    }

    @Test
    void fewLocalResultsAreCompletedFromTheExternalCatalogueAndSaved() {
        foods.stored.add(OATS);
        var skyr = Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922");
        external.answer = List.of(skyr);

        var result = handler.handle(new SearchFoodsQuery("oat")).orElseThrow();

        assertThat(result).extracting(FoodView::name).containsExactly("Oats, rolled", "Skyr (Arla)");
        assertThat(external.limits).containsExactly(SearchFoodsHandler.MAX_RESULTS - 1);   // only the free places
        assertThat(dispatched).containsExactly(new ImportFoodsCommand(List.of(skyr)));        // written by a command
        assertThat(foods.added).containsExactly(skyr);                    // now part of the local catalogue
    }

    @Test
    void aProductSavedEarlierIsReusedAndNotSavedTwice() {
        var savedEarlier = Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922");
        foods.stored.add(savedEarlier);
        foods.matchNothing = true;                                        // e.g. searched with other words
        external.answer = List.of(Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922"));

        var result = handler.handle(new SearchFoodsQuery("skyr natural")).orElseThrow();

        assertThat(result).extracting(FoodView::id).containsExactly(savedEarlier.id().value());   // the same FitSync id
        assertThat(foods.added).isEmpty();
    }

    @Test
    void aProductAlreadyAmongTheLocalResultsIsNotListedTwice() {
        var savedEarlier = Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922");
        foods.stored.add(savedEarlier);
        external.answer = List.of(Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922"),
                Food.external(FoodId.newId(), "Skyr (Arla)", SOME, "5000112637922"));   // even twice in one answer

        assertThat(handler.handle(new SearchFoodsQuery("skyr")).orElseThrow()).hasSize(1);
        assertThat(foods.added).isEmpty();
    }

    @Test
    void anUnavailableExternalCatalogueStillGivesTheLocalResults() {
        foods.stored.add(OATS);
        external.answer = List.of();                                      // what the adapter returns on failure

        assertThat(handler.handle(new SearchFoodsQuery("oat")).orElseThrow()).extracting(FoodView::name)
                .containsExactly("Oats, rolled");
    }

    /** Keeps foods in a list; the search is "name contains, ignoring case", like the real one. */
    private static final class InMemoryFoodRepository implements FoodRepository {
        final List<Food> stored = new ArrayList<>();
        final List<Food> added = new ArrayList<>();
        final List<String> searches = new ArrayList<>();
        boolean matchNothing;

        @Override
        public List<Food> search(FoodSearch search, int limit) {
            searches.add(search.text());
            if (matchNothing) {
                return List.of();
            }
            return stored.stream().filter(f -> f.name().toLowerCase().contains(search.text().toLowerCase()))
                    .limit(limit).toList();
        }

        @Override
        public Optional<Food> findById(FoodId id) {
            return stored.stream().filter(food -> food.id().equals(id)).findFirst();
        }

        @Override
        public List<Food> findByExternalIds(Collection<String> externalIds) {
            return stored.stream().filter(f -> f.externalId().map(externalIds::contains).orElse(false)).toList();
        }

        @Override
        public void add(Food food) {
            stored.add(food);
            added.add(food);
        }
    }

    /** Answers every search with {@link #answer} and writes down what it was asked. */
    private static final class FakeFoodCatalog implements FoodCatalog {
        List<Food> answer = List.of();
        final List<String> searches = new ArrayList<>();
        final List<Integer> limits = new ArrayList<>();

        @Override
        public List<Food> search(FoodSearch search, int limit) {
            searches.add(search.text());
            limits.add(limit);
            return answer;
        }
    }
}
