package com.fitsync.nutrition.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** FR-10 over real HTTP: every logged-in user can search the food catalogue. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FoodApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void aClientFindsFoodsWithTheirValuesPer100g() throws Exception {
        mvc.perform(get("/api/v1/foods").param("query", "oats").header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("f0000000-0000-0000-0000-000000000019"))
                .andExpect(jsonPath("$[0].name").value("Oats, rolled"))
                .andExpect(jsonPath("$[0].kcal").value(379.0))
                .andExpect(jsonPath("$[0].proteinG").value(13.2))
                .andExpect(jsonPath("$[0].carbsG").value(67.7))
                .andExpect(jsonPath("$[0].fatG").value(6.5));
    }

    @Test
    void coachesCanSearchToo() throws Exception {
        mvc.perform(get("/api/v1/foods").param("query", "banana").header("Authorization", "Bearer " + logIn("COACH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Banana"));
    }

    @Test
    void anUnknownFoodGivesAnEmptyList() throws Exception {
        mvc.perform(get("/api/v1/foods").param("query", "dragonfruit")
                        .header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void aTooShortOrMissingSearchIsExplained() throws Exception {
        String token = logIn("CLIENT");
        mvc.perform(get("/api/v1/foods").param("query", "o").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("nutrition.food.query.invalid"));
        mvc.perform(get("/api/v1/foods").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("nutrition.food.query.invalid"));
    }

    @Test
    void theCatalogueNeedsAToken() throws Exception {
        mvc.perform(get("/api/v1/foods").param("query", "oats")).andExpect(status().isUnauthorized());
    }

    private String logIn(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
