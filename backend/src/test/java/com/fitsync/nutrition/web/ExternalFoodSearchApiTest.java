package com.fitsync.nutrition.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * FR-10 end to end with an external catalogue: a fake stands in for Open Food Facts (the real adapter is tested in
 * {@code OpenFoodFactsAdapterTest}), so this test checks the wiring, the saving and the reuse, with no internet.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ExternalFoodSearchApiTest.FakeExternalCatalogue.class})
class ExternalFoodSearchApiTest {

    /** A barcode no other test uses, so the saved product is this test's own. */
    static final String BARCODE = "quark-" + UUID.randomUUID().toString().substring(0, 8);
    static final AtomicInteger CALLS = new AtomicInteger();

    @TestConfiguration
    static class FakeExternalCatalogue {
        @Bean
        @Primary
        FoodCatalog fakeOpenFoodFacts() {
            return (FoodSearch search, int limit) -> {
                CALLS.incrementAndGet();
                return search.text().contains("quark")
                        ? List.of(Food.external(FoodId.newId(), "Quark lean (Milbona)", Macros.of("67", "12", "4", "0.2"),
                                BARCODE))
                        : List.of();
            };
        }
    }

    @Autowired
    MockMvc mvc;

    @Test
    void anExternalFoodIsSavedAndKeepsItsFitSyncId() throws Exception {
        String token = logIn();

        String first = mvc.perform(get("/api/v1/foods").param("query", "quark").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Quark lean (Milbona)"))
                .andExpect(jsonPath("$[0].proteinG").value(12.0))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(first, "$[0].id");

        // Searched again: found in the local catalogue, with the same id, and not stored a second time.
        mvc.perform(get("/api/v1/foods").param("query", "quark lean").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void searchesAnsweredLocallyDoNotCallTheExternalCatalogue() throws Exception {
        int before = CALLS.get();

        // "ra" matches far more than 5 seeded foods.
        mvc.perform(get("/api/v1/foods").param("query", "ra").header("Authorization", "Bearer " + logIn()))
                .andExpect(status().isOk());

        assertThat(CALLS.get()).isEqualTo(before);
    }

    private String logIn() throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "CLIENT"}""".formatted(UUID.randomUUID());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
