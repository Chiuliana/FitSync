package com.fitsync.nutrition.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.test.web.servlet.ResultActions;

/** FR-11 end to end: {@code POST /api/v1/recipes} and {@code GET /api/v1/recipes/{id}}, with the seeded foods. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RecipeApiTest {

    private static final String OATS = "f0000000-0000-0000-0000-000000000019";
    private static final String MILK = "f0000000-0000-0000-0000-000000000014";
    private static final String BANANA = "f0000000-0000-0000-0000-000000000030";
    private static final String WHEY = "f0000000-0000-0000-0000-000000000018";

    private static final String PORRIDGE = """
            {"name": "Porridge", "items": [
                {"foodId": "%s", "grams": 40}, {"foodId": "%s", "grams": 200}, {"foodId": "%s", "grams": 120}
            ]}""".formatted(OATS, MILK, BANANA);

    @Autowired
    MockMvc mvc;

    @Test
    void createsARecipeFromFoodsAndAnswersWithItsMacros() throws Exception {
        String token = logIn("CLIENT");

        String body = create(token, PORRIDGE)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/recipes/")))
                .andExpect(jsonPath("$.name").value("Porridge"))
                .andExpect(jsonPath("$.weightG").value(360.0))
                .andExpect(jsonPath("$.total.kcal").value(352.4))
                .andExpect(jsonPath("$.total.proteinG").value(13.4))
                .andExpect(jsonPath("$.total.carbsG").value(64.04))
                .andExpect(jsonPath("$.total.fatG").value(5.96))
                .andExpect(jsonPath("$.per100g.kcal").value(97.89))
                .andExpect(jsonPath("$.items[0].kind").value("FOOD"))
                .andExpect(jsonPath("$.items[0].name").value("Oats, rolled"))
                .andExpect(jsonPath("$.items[0].macros.kcal").value(151.6))
                .andReturn().getResponse().getContentAsString();

        // read back from the database: the same numbers
        mvc.perform(get("/api/v1/recipes/" + JsonPath.read(body, "$.id")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total.kcal").value(352.4))
                .andExpect(jsonPath("$.items.length()").value(3));
    }

    @Test
    void aRecipeCanContainAnotherOfTheClientsRecipes() throws Exception {
        String token = logIn("CLIENT");
        String porridgeId = idOf(create(token, PORRIDGE));

        String bowl = idOf(create(token, """
                {"name": "Protein breakfast bowl", "items": [
                    {"recipeId": "%s", "grams": 180}, {"foodId": "%s", "grams": 30}
                ]}""".formatted(porridgeId, WHEY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total.kcal").value(296.2))
                .andExpect(jsonPath("$.total.proteinG").value(30.7))
                .andExpect(jsonPath("$.items[0].kind").value("RECIPE"))
                .andExpect(jsonPath("$.items[0].recipeId").value(porridgeId)));

        mvc.perform(get("/api/v1/recipes").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$[*].name").value(contains("Porridge",
                        "Protein breakfast bowl")))
                .andExpect(jsonPath("$[1].id").value(bowl));
    }

    @Test
    void anotherClientsRecipeIsNotFoundAndCannotBeUsed() throws Exception {
        String anasPorridge = idOf(create(logIn("CLIENT"), PORRIDGE));
        String bob = logIn("CLIENT");

        mvc.perform(get("/api/v1/recipes/" + anasPorridge).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("nutrition.recipe.not-found"));
        create(bob, """
                {"name": "Copy", "items": [{"recipeId": "%s", "grams": 100}]}""".formatted(anasPorridge))
                .andExpect(status().isBadRequest())                          // an id in the body: 400, as in Training
                .andExpect(jsonPath("$.code").value("nutrition.recipe.not-found"));
        mvc.perform(get("/api/v1/recipes").header("Authorization", "Bearer " + bob))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void explainsInvalidRecipesWithStableCodes() throws Exception {
        String token = logIn("CLIENT");

        create(token, """
                {"name": "Empty", "items": []}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("nutrition.recipe.empty"));
        create(token, """
                {"name": "", "items": [{"foodId": "%s", "grams": 40}]}""".formatted(OATS))
                .andExpect(jsonPath("$.code").value("nutrition.recipe.name.invalid"));
        create(token, """
                {"name": "Both", "items": [{"foodId": "%s", "recipeId": "%s", "grams": 40}]}"""
                .formatted(OATS, UUID.randomUUID()))
                .andExpect(jsonPath("$.code").value("nutrition.recipe.item.invalid"));
        create(token, """
                {"name": "Too much", "items": [{"foodId": "%s", "grams": 15000}]}""".formatted(OATS))
                .andExpect(jsonPath("$.code").value("nutrition.grams.invalid"));
        create(token, """
                {"name": "Too heavy", "items": [{"foodId": "%s", "grams": 6000}, {"foodId": "%s", "grams": 5000}]}"""
                .formatted(OATS, OATS))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("nutrition.recipe.too-heavy"));
        create(token, """
                {"name": "Unknown", "items": [{"foodId": "%s", "grams": 40}]}""".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("nutrition.food.not-found"));
        mvc.perform(get("/api/v1/recipes/" + UUID.randomUUID()).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void recipesAreForClientsOnly() throws Exception {
        create(logIn("COACH"), PORRIDGE).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/recipes").contentType(MediaType.APPLICATION_JSON).content(PORRIDGE))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions create(String token, String json) throws Exception {
        return mvc.perform(post("/api/v1/recipes").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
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
