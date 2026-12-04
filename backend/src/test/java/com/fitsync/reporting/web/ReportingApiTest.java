package com.fitsync.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * FR-26 to FR-28 end to end, over the real modules: what a client logs in Nutrition, Training and Body Metrics shows
 * on the dashboard and in the reports, the coach sees the per-client report of their own clients only, and the report
 * downloads as CSV.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReportingApiTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String OATS = "f0000000-0000-0000-0000-000000000019";
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void theDashboardShowsTheDayFromFourModules() throws Exception {
        var ana = register("CLIENT");
        logDay(ana);

        get(ana, "/api/v1/dashboard").andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(TODAY.toString()))
                .andExpect(jsonPath("$.nutrition.kcal").value(379))               // 100 g of oats
                .andExpect(jsonPath("$.nutrition.waterMl").value(500))
                .andExpect(jsonPath("$.training.workouts").value(1))
                .andExpect(jsonPath("$.training.volumeKg").value(400))            // 5 × 80 kg
                .andExpect(jsonPath("$.weight.kg").value(64.2))
                .andExpect(jsonPath("$.goal").doesNotExist());
        get(ana, "/api/v1/dashboard?date=" + TODAY.minusDays(1))
                .andExpect(jsonPath("$.training.workouts").value(0))
                .andExpect(jsonPath("$.weight").doesNotExist());
    }

    @Test
    void theClientReadsTheirWeekAndMonthAndDownloadsTheCsv() throws Exception {
        var ana = register("CLIENT");
        logDay(ana);

        get(ana, "/api/v1/reports/weekly").andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("WEEKLY"))
                .andExpect(jsonPath("$.rows.length()").value(7))
                .andExpect(jsonPath("$.summary.workouts").value(1))
                .andExpect(jsonPath("$.summary.daysWithFood").value(1))
                .andExpect(jsonPath("$.notes[0]").value("You trained on 1 of 7 days and logged food on 1 of 7 days."));
        get(ana, "/api/v1/reports/monthly").andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("MONTHLY"))
                .andExpect(jsonPath("$.summary.days").value(TODAY.lengthOfMonth()));

        var csv = get(ana, "/api/v1/reports/export?format=csv&period=weekly").andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", startsWith(
                        "attachment; filename=\"fitsync-weekly-")))
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv).startsWith("label,from,to,workouts,").contains("\r\nTOTAL,");

        get(ana, "/api/v1/reports/export?format=pdf").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("reporting.format.unsupported"));
        get(ana, "/api/v1/reports/export?period=yearly").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("reporting.period.unknown"));
    }

    @Test
    void aCoachReadsOnlyTheirOwnClientsReports() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        var eve = register("CLIENT");                                              // not Maria's client
        logDay(ana);

        get(maria, "/api/v1/reports/weekly?clientId=" + ana.id()).andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("COACH_CLIENT"))
                .andExpect(jsonPath("$.clientId").value(ana.id()))
                .andExpect(jsonPath("$.notes[0]").value("Training: 1 workout, 1 a week on average."));
        get(maria, "/api/v1/reports/monthly?clientId=" + eve.id()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("reporting.client.not-found"));
        get(maria, "/api/v1/reports/weekly").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("reporting.client.required"));
        get(maria, "/api/v1/reports/export?period=monthly&clientId=" + ana.id()).andExpect(status().isOk());
        get(maria, "/api/v1/dashboard").andExpect(status().isForbidden());        // the dashboard is the client's
    }

    @Test
    void aClientCannotReadAnotherClientsReport() throws Exception {
        var ana = register("CLIENT");
        var eve = register("CLIENT");

        get(eve, "/api/v1/reports/weekly?clientId=" + ana.id()).andExpect(status().isNotFound());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/reports/weekly")).andExpect(status().isUnauthorized());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/dashboard")).andExpect(status().isUnauthorized());
    }

    /** Today: 100 g of oats, 500 ml of water, a bench workout of 5 × 80 kg, and a weigh-in of 64.2 kg. */
    private void logDay(Account client) throws Exception {
        send(client, "/api/v1/meals", """
                {"date": "%s", "mealType": "BREAKFAST", "foodId": "%s", "grams": 100}""".formatted(TODAY, OATS))
                .andExpect(status().isCreated());
        send(client, "/api/v1/water", """
                {"date": "%s", "ml": 500}""".formatted(TODAY)).andExpect(status().isCreated());
        send(client, "/api/v1/body-weight", """
                {"date": "%s", "kg": 64.2}""".formatted(TODAY)).andExpect(status().is2xxSuccessful());
        String workout = JsonPath.read(body(send(client, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(client, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
        send(client, WORKOUTS + "/" + workout + "/sets", """
                {"sessionExerciseId": "%s", "reps": 5, "weightKg": 80, "rpe": 8}""".formatted(bench))
                .andExpect(status().isCreated());
        send(client, WORKOUTS + "/" + workout + "/complete", null).andExpect(status().isOk());
    }

    private Account clientOf(Account coach) throws Exception {
        var client = register("CLIENT");
        String id = JsonPath.read(body(send(coach, "/api/v1/coach/clients", """
                {"email": "%s"}""".formatted(client.email()))), "$.id");
        send(client, "/api/v1/me/coaches/" + id + "/accept", null).andExpect(status().isOk());
        return client;
    }

    private Account register(String role) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String credentials = """
                {"email": "%s", "password": "gym-2026", "role": "%s"}""".formatted(email, role);
        String id = JsonPath.read(body(mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(credentials))), "$.userId");
        return new Account(id, email, JsonPath.read(body(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(credentials))), "$.accessToken"));
    }

    private ResultActions get(Account account, String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url)
                .header("Authorization", "Bearer " + account.token()));
    }

    private ResultActions send(Account account, String url, String json) throws Exception {
        var request = post(url).header("Authorization", "Bearer " + account.token());
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
