package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Adapter pattern (pattern 7), FR-10: Open Food Facts' JSON in, the domain's {@link Food}s out. A fake HTTP server
 * plays Open Food Facts, so the test never calls the internet and can send the bad answers real data contains.
 */
class OpenFoodFactsAdapterTest {

    private static final String BASE_URL = "https://off.test";

    private MockRestServiceServer server;
    private OpenFoodFactsAdapter adapter;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder().baseUrl(BASE_URL).defaultHeader(HttpHeaders.USER_AGENT, "FitSync/test");
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new OpenFoodFactsAdapter(builder.build());
    }

    @Test
    void asksOpenFoodFactsInItsOwnFormat() {
        server.expect(requestTo(containsString(BASE_URL + OpenFoodFactsAdapter.SEARCH_PATH)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("q", "skyr"))
                .andExpect(queryParam("page_size", "7"))
                .andExpect(queryParam("fields", containsString("nutriments")))
                .andExpect(header(HttpHeaders.USER_AGENT, "FitSync/test"))
                .andRespond(withSuccess("{\"hits\": []}", MediaType.APPLICATION_JSON));

        assertThat(adapter.search(new FoodSearch("skyr"), 7)).isEmpty();
        server.verify();
    }

    @Test
    void translatesAProductIntoAFoodWithExactValuesPer100g() {
        respondWith("""
                {"count": 1, "took": 12, "hits": [{
                    "code": "5000112637922",
                    "product_name": "Skyr natural",
                    "brands": ["Arla", "Arla Foods"],
                    "nutriments": {"energy-kcal_100g": 63.0, "proteins_100g": 10.999999618530273,
                                   "carbohydrates_100g": 3.956, "fat_100g": "0.2", "salt_100g": 0.1}
                }]}""");

        Food skyr = adapter.search(new FoodSearch("skyr"), 10).getFirst();

        assertThat(skyr.name()).isEqualTo("Skyr natural (Arla)");          // the first brand is added
        assertThat(skyr.externalId()).hasValue("5000112637922");
        // Float noise rounded to two decimals; a value written as text read as a number.
        assertThat(skyr.per100g()).isEqualTo(Macros.of("63", "11", "3.96", "0.2"));
    }

    @Test
    void convertsKilojoulesWhenTheKilocaloriesAreMissing() {
        respondWith("""
                {"hits": [{"code": "1", "product_name": "Rye crispbread",
                    "nutriments": {"energy-kj_100g": 1540, "proteins_100g": 9, "carbohydrates_100g": 60, "fat_100g": 2}}]}""");

        assertThat(adapter.search(new FoodSearch("rye"), 10).getFirst().per100g().kcal())
                .isEqualByComparingTo("368.07");                            // 1540 / 4.184
    }

    @Test
    void doesNotRepeatTheBrandWhenTheNameAlreadyHasIt() {
        respondWith("""
                {"hits": [{"code": "2", "product_name": "Alpro soya drink", "brands": "Alpro, Danone",
                    "nutriments": {"energy-kcal_100g": 39, "proteins_100g": 3, "carbohydrates_100g": 2.5, "fat_100g": 1.8}}]}""");

        // brands given as text, the older format, is understood too
        assertThat(adapter.search(new FoodSearch("soya"), 10).getFirst().name()).isEqualTo("Alpro soya drink");
    }

    @Test
    void leavesOutProductsThatCannotBeTrusted() {
        respondWith("""
                {"hits": [
                    {"code": "10", "product_name": "No fat value",
                     "nutriments": {"energy-kcal_100g": 50, "proteins_100g": 1, "carbohydrates_100g": 10}},
                    {"code": "11", "product_name": "",
                     "nutriments": {"energy-kcal_100g": 50, "proteins_100g": 1, "carbohydrates_100g": 10, "fat_100g": 1}},
                    {"product_name": "No barcode",
                     "nutriments": {"energy-kcal_100g": 50, "proteins_100g": 1, "carbohydrates_100g": 10, "fat_100g": 1}},
                    {"code": "12", "product_name": "Impossible: 150 g of macros in 100 g",
                     "nutriments": {"energy-kcal_100g": 500, "proteins_100g": 50, "carbohydrates_100g": 50, "fat_100g": 50}},
                    {"code": "13", "product_name": "Text that is not a number",
                     "nutriments": {"energy-kcal_100g": "n/a", "proteins_100g": 1, "carbohydrates_100g": 10, "fat_100g": 1}},
                    {"code": "14", "product_name": "No nutriments at all", "brands": []},
                    {"code": "15", "product_name": "The only good one",
                     "nutriments": {"energy-kcal_100g": 50, "proteins_100g": 1, "carbohydrates_100g": 10, "fat_100g": 1}}
                ]}""");

        assertThat(adapter.search(new FoodSearch("any"), 10)).extracting(Food::name).containsExactly("The only good one");
    }

    @Test
    void cutsAVeryLongNameToTheLongestAllowed() {
        respondWith("""
                {"hits": [{"code": "3", "product_name": "%s",
                    "nutriments": {"energy-kcal_100g": 50, "proteins_100g": 1, "carbohydrates_100g": 10, "fat_100g": 1}}]}"""
                .formatted("a".repeat(200)));

        assertThat(adapter.search(new FoodSearch("aa"), 10).getFirst().name()).hasSize(Food.MAX_NAME_LENGTH);
    }

    @Test
    void anErrorTimeoutOrUnreadableAnswerGivesNoFoodsInsteadOfFailing() {
        server.expect(requestTo(containsString(OpenFoodFactsAdapter.SEARCH_PATH))).andRespond(withServerError());
        assertThat(adapter.search(new FoodSearch("oat"), 10)).isEmpty();

        server.reset();
        server.expect(requestTo(containsString(OpenFoodFactsAdapter.SEARCH_PATH)))
                .andRespond(withException(new SocketTimeoutException("read timed out")));
        assertThat(adapter.search(new FoodSearch("oat"), 10)).isEmpty();

        server.reset();
        server.expect(requestTo(containsString(OpenFoodFactsAdapter.SEARCH_PATH)))
                .andRespond(withSuccess("<html>maintenance</html>", MediaType.APPLICATION_JSON));
        assertThat(adapter.search(new FoodSearch("oat"), 10)).isEmpty();

        server.reset();
        server.expect(requestTo(containsString(OpenFoodFactsAdapter.SEARCH_PATH)))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThat(adapter.search(new FoodSearch("oat"), 10)).isEmpty();
    }

    @Test
    void returnsAtMostTheLimitAndDoesNotCallForNothing() {
        assertThat(adapter.search(new FoodSearch("oat"), 0)).isEmpty();   // no request expected: verify() below
        server.verify();

        respondWith("""
                {"hits": [
                    {"code": "21", "product_name": "One", "nutriments": {"energy-kcal_100g": 1, "proteins_100g": 0, "carbohydrates_100g": 0, "fat_100g": 0}},
                    {"code": "22", "product_name": "Two", "nutriments": {"energy-kcal_100g": 1, "proteins_100g": 0, "carbohydrates_100g": 0, "fat_100g": 0}}
                ]}""");
        assertThat(adapter.search(new FoodSearch("oat"), 1)).extracting(Food::name).containsExactly("One");
    }

    @Test
    void theConfigurationUsesOpenFoodFactsOnlyWhenEnabled() {
        var configuration = new NutritionConfiguration();
        var on = new OpenFoodFactsProperties(true, URI.create(BASE_URL), "FitSync/test", Duration.ofSeconds(1),
                Duration.ofSeconds(1));
        var off = new OpenFoodFactsProperties(false, URI.create(BASE_URL), "FitSync/test", Duration.ofSeconds(1),
                Duration.ofSeconds(1));

        assertThat(configuration.externalFoodCatalog(on)).isInstanceOf(OpenFoodFactsAdapter.class);
        assertThat(configuration.externalFoodCatalog(off).search(new FoodSearch("oat"), 10))
                .isEmpty();
    }

    private void respondWith(String json) {
        server.expect(requestTo(containsString(OpenFoodFactsAdapter.SEARCH_PATH)))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }
}
