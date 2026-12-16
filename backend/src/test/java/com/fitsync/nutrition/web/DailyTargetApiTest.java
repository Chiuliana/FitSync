package com.fitsync.nutrition.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.DailyTargetReached;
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
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-12, FR-13 end to end, across three modules: the profile is filled in (Identity), the weight logged (Body
 * Metrics), and the target worked out (Nutrition), which then shows in the day. Ana: 30, female, 165 cm, moderately
 * active, 60 kg; the same numbers as the domain tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class DailyTargetApiTest {

    private static final String TARGET = "/api/v1/nutrition/target";
    private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationEvents applicationEvents;

    @Test
    void theTargetIsWorkedOutFromTheProfileAndTheWeightOfTheOtherModules() throws Exception {
        String ana = logIn("CLIENT");
        fillInProfile(ana, "MAINTAIN");
        logWeight(ana, "60");

        setTarget(ana, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formula").value("MIFFLIN_ST_JEOR"))
                .andExpect(jsonPath("$.goal").value("MAINTAIN"))
                .andExpect(jsonPath("$.weightKg").value(60.0))
                .andExpect(jsonPath("$.bmrKcal").value(1320))
                .andExpect(jsonPath("$.tdeeKcal").value(2046))
                .andExpect(jsonPath("$.kcal").value(2046))
                .andExpect(jsonPath("$.proteinG").value(108))
                .andExpect(jsonPath("$.carbsG").value(251))
                .andExpect(jsonPath("$.fatG").value(68))
                .andExpect(jsonPath("$.waterMl").value(2100));
        mvc.perform(get(TARGET).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kcal").value(2046));
        // no body at all means "all defaults", like {}
        mvc.perform(put(TARGET).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formula").value("MIFFLIN_ST_JEOR"));
    }

    @Test
    void katchMcArdleOnACutWithTheBodyFatTheClientGives() throws Exception {
        String ana = logIn("CLIENT");
        fillInProfile(ana, "CUT");
        logWeight(ana, "60");

        setTarget(ana, """
                {"formula": "KATCH_MCARDLE"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("nutrition.formula.body-fat-required"));
        setTarget(ana, """
                {"formula": "KATCH_MCARDLE", "bodyFatPercent": 25}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tdeeKcal").value(2080))
                .andExpect(jsonPath("$.kcal").value(1664))                    // 2080 × 0.8
                .andExpect(jsonPath("$.bodyFatPercent").value(25.0));
    }

    @Test
    void aNewGoalRecalculatesTheTargetWithTheFormulaTheClientChose() throws Exception {
        String ana = logIn("CLIENT");
        fillInProfile(ana, "CUT");
        logWeight(ana, "60");
        setTarget(ana, """
                {"formula": "KATCH_MCARDLE", "bodyFatPercent": 25}""")
                .andExpect(jsonPath("$.kcal").value(1664));                   // 2080 × 0.8

        fillInProfile(ana, "BULK");

        mvc.perform(get(TARGET).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goal").value("BULK"))
                .andExpect(jsonPath("$.formula").value("KATCH_MCARDLE"))
                .andExpect(jsonPath("$.bodyFatPercent").value(25.0))
                .andExpect(jsonPath("$.kcal").value(2288));                   // 2080 × 1.1
    }

    @Test
    void theDayShowsWhatIsLeftOfTheTarget() throws Exception {
        String ana = logIn("CLIENT");
        fillInProfile(ana, "MAINTAIN");
        logWeight(ana, "60");
        setTarget(ana, "{}");
        mvc.perform(post("/api/v1/water").header("Authorization", "Bearer " + ana)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"date": "%s", "ml": 500}""".formatted(TODAY)));
        mvc.perform(post("/api/v1/meals").header("Authorization", "Bearer " + ana)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"date": "%s", "mealType": "BREAKFAST", "foodId": "f0000000-0000-0000-0000-000000000019",
                         "grams": 40}""".formatted(TODAY)));                // oats: 151.60 kcal

        mvc.perform(get("/api/v1/nutrition/days/" + TODAY).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.target.kcal").value(2046))
                .andExpect(jsonPath("$.target.remainingKcal").value(1894))     // 2046 − 152
                .andExpect(jsonPath("$.target.waterMl").value(2100))
                .andExpect(jsonPath("$.target.remainingWaterMl").value(1600));
    }

    @Test
    void reachingTheCalorieTargetIsAnnouncedThroughTheRealDispatcher() throws Exception {
        String ana = logIn("CLIENT");
        fillInProfile(ana, "MAINTAIN");
        logWeight(ana, "60");
        setTarget(ana, "{}");                                                // 2046 kcal

        logOats(ana, 500);                                                   // 1895 kcal
        logOats(ana, 50);                                                    // 2084.50 → 2085: reached
        logOats(ana, 50);                                                    // already above

        assertThat(applicationEvents.stream(DailyTargetReached.class)).singleElement().satisfies(event -> {
            assertThat(event.targetKcal()).isEqualTo(2046);
            assertThat(event.eatenKcal()).isEqualTo(2085);
            assertThat(event.date().value()).isEqualTo(TODAY);
        });
    }

    private void logOats(String token, int grams) throws Exception {
        mvc.perform(post("/api/v1/meals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"date": "%s", "mealType": "SNACK", "foodId": "f0000000-0000-0000-0000-000000000019",
                                 "grams": %d}""".formatted(TODAY, grams)))
                .andExpect(status().isCreated());
    }

    @Test
    void explainsWhatIsMissingBeforeATargetCanBeSet() throws Exception {
        String ana = logIn("CLIENT");

        mvc.perform(get(TARGET).header("Authorization", "Bearer " + ana))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("nutrition.target.not-set"));
        setTarget(ana, "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("nutrition.target.profile-missing"));
        fillInProfile(ana, "CUT");
        setTarget(ana, "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("nutrition.target.weight-missing"));
        setTarget(ana, """
                {"formula": "KETO"}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("nutrition.formula.unknown"));
    }

    @Test
    void targetsAreForClientsOnly() throws Exception {
        setTarget(logIn("COACH"), "{}").andExpect(status().isForbidden());
        mvc.perform(get(TARGET)).andExpect(status().isUnauthorized());
    }

    private void fillInProfile(String token, String goal) throws Exception {
        mvc.perform(put("/api/v1/me/profile").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"birthDate": "%s", "sex": "FEMALE", "heightCm": 165, "activityLevel": "MODERATE",
                                 "goal": "%s"}""".formatted(TODAY.minusYears(30).minusMonths(1), goal)))
                .andExpect(status().is2xxSuccessful());
    }

    private void logWeight(String token, String kg) throws Exception {
        mvc.perform(post("/api/v1/body-weight").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"date": "%s", "kg": %s}""".formatted(TODAY, kg)))
                .andExpect(status().isOk());
    }

    private ResultActions setTarget(String token, String json) throws Exception {
        return mvc.perform(put(TARGET).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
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
