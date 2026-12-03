package com.fitsync.nutrition.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** FR-10, FR-13 end to end: a whole day of meals and water, then the day's totals, with the seeded foods. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class NutritionLogApiTest {

    private static final String OATS = "f0000000-0000-0000-0000-000000000019";
    private static final String MILK = "f0000000-0000-0000-0000-000000000014";
    private static final String BANANA = "f0000000-0000-0000-0000-000000000030";

    /** The server's today: a day the API always accepts. */
    private static final String TODAY = LocalDate.now(ZoneOffset.UTC).toString();

    @Autowired
    MockMvc mvc;

    @Test
    void aWholeDayOfMealsAndWaterAddsUp() throws Exception {
        String token = logIn("CLIENT");
        String porridge = JsonPath.read(mvc.perform(post("/api/v1/recipes").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Porridge", "items": [{"foodId": "%s", "grams": 40}, {"foodId": "%s", "grams": 200},
                                                       {"foodId": "%s", "grams": 120}]}""".formatted(OATS, MILK, BANANA)))
                .andReturn().getResponse().getContentAsString(), "$.id");

        // breakfast: three quarters of the 360 g porridge = 264.30 kcal
        meal(token, """
                {"date": "%s", "mealType": "BREAKFAST", "recipeId": "%s", "grams": 270}""".formatted(TODAY, porridge))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("RECIPE"))
                .andExpect(jsonPath("$.name").value("Porridge"))
                .andExpect(jsonPath("$.macros.kcal").value(264.3));
        // snack: 120 g of banana = 106.80 kcal
        meal(token, """
                {"date": "%s", "mealType": "snack", "foodId": "%s", "grams": 120}""".formatted(TODAY, BANANA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealType").value("SNACK"))
                .andExpect(jsonPath("$.macros.kcal").value(106.8));
        // dinner, typed in by hand
        meal(token, """
                {"date": "%s", "mealType": "DINNER",
                 "manual": {"name": "Restaurant pasta", "kcal": 850, "proteinG": 30, "carbsG": 110, "fatG": 28}}"""
                .formatted(TODAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.grams").doesNotExist());
        water(token, 250).andExpect(status().isCreated()).andExpect(jsonPath("$.ml").value(250));
        water(token, 500).andExpect(status().isCreated());

        // 264.30 + 106.80 + 850 = 1221.10 kcal
        mvc.perform(get("/api/v1/nutrition/days/" + TODAY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(TODAY))
                .andExpect(jsonPath("$.total.kcal").value(1221.1))
                .andExpect(jsonPath("$.byMealType.BREAKFAST.kcal").value(264.3))
                .andExpect(jsonPath("$.byMealType.LUNCH.kcal").value(0.0))
                .andExpect(jsonPath("$.byMealType.DINNER.kcal").value(850.0))
                .andExpect(jsonPath("$.meals.length()").value(3))
                .andExpect(jsonPath("$.meals[0].mealType").value("BREAKFAST"))
                .andExpect(jsonPath("$.meals[2].mealType").value("SNACK"))
                .andExpect(jsonPath("$.waterMl").value(750));
    }

    @Test
    void eachClientSeesOnlyTheirOwnDay() throws Exception {
        String ana = logIn("CLIENT");
        meal(ana, """
                {"date": "%s", "mealType": "LUNCH", "foodId": "%s", "grams": 100}""".formatted(TODAY, OATS));
        water(ana, 300);

        mvc.perform(get("/api/v1/nutrition/days/" + TODAY).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(jsonPath("$.meals.length()").value(0))
                .andExpect(jsonPath("$.total.kcal").value(0.0))
                .andExpect(jsonPath("$.waterMl").value(0));
    }

    @Test
    void explainsInvalidEntriesWithStableCodes() throws Exception {
        String token = logIn("CLIENT");
        String farFuture = LocalDate.now(ZoneOffset.UTC).plusDays(5).toString();

        meal(token, """
                {"date": "%s", "mealType": "LUNCH", "foodId": "%s", "grams": 100}""".formatted(farFuture, OATS))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("nutrition.date.invalid"));
        meal(token, """
                {"date": "%s", "mealType": "BRUNCH", "foodId": "%s", "grams": 100}""".formatted(TODAY, OATS))
                .andExpect(jsonPath("$.code").value("nutrition.meal.type.invalid"));
        meal(token, """
                {"date": "%s", "mealType": "LUNCH", "grams": 100}""".formatted(TODAY))
                .andExpect(jsonPath("$.code").value("nutrition.meal.source.invalid"));
        meal(token, """
                {"date": "%s", "mealType": "LUNCH", "manual": {"name": "Pasta", "kcal": -5, "proteinG": 1,
                 "carbsG": 1, "fatG": 1}}""".formatted(TODAY))
                .andExpect(jsonPath("$.code").value("nutrition.macros.invalid"));
        meal(token, """
                {"date": "%s", "mealType": "LUNCH", "foodId": "%s", "grams": 100}""".formatted(TODAY, UUID.randomUUID()))
                .andExpect(jsonPath("$.code").value("nutrition.food.not-found"));
        water(token, 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("nutrition.water.ml.invalid"));
        mvc.perform(get("/api/v1/nutrition/days/yesterday").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dailyLoggingIsForClientsOnly() throws Exception {
        String coach = logIn("COACH");

        water(coach, 250).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/nutrition/days/" + TODAY).header("Authorization", "Bearer " + coach))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/water").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions meal(String token, String json) throws Exception {
        return mvc.perform(post("/api/v1/meals").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions water(String token, int ml) throws Exception {
        return mvc.perform(post("/api/v1/water").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"date": "%s", "ml": %d}""".formatted(TODAY, ml)));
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
