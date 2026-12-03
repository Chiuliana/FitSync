package com.fitsync.metrics.web;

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

/** FR-14, FR-15 end to end: {@code POST /api/v1/body-weight} and the chart {@code GET /api/v1/body-weight}. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BodyWeightApiTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);

    @Autowired
    MockMvc mvc;

    @Test
    void logsAWeekAndDrawsTheChartWithTheMovingAverage() throws Exception {
        String token = logIn("CLIENT");
        // the week of MovingAverageTest, ending today: day 1 = 7 days ago ... day 8 = today
        String[] kg = {"76.0", "75.4", "76.2", null, "75.0", "75.8", "75.2", "74.6"};
        for (int i = 0; i < kg.length; i++) {
            if (kg[i] != null) {
                log(token, TODAY.minusDays(7 - i), kg[i]).andExpect(status().isOk());
            }
        }

        mvc.perform(get("/api/v1/body-weight").param("from", TODAY.minusDays(4).toString())
                        .param("to", TODAY.toString()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(5))
                .andExpect(jsonPath("$.days[0].kg").doesNotExist())            // day 4: no weigh-in
                .andExpect(jsonPath("$.days[0].average7dKg").value(75.87))
                .andExpect(jsonPath("$.days[3].kg").value(75.2))
                .andExpect(jsonPath("$.days[3].average7dKg").value(75.6))
                .andExpect(jsonPath("$.days[4].date").value(TODAY.toString()))
                .andExpect(jsonPath("$.days[4].average7dKg").value(75.37));
    }

    @Test
    void weighingAgainTheSameDayCorrectsIt() throws Exception {
        String token = logIn("CLIENT");
        String first = JsonPath.read(log(token, TODAY, "76.4").andReturn().getResponse().getContentAsString(), "$.id");

        log(token, TODAY, "75.4")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(first))
                .andExpect(jsonPath("$.kg").value(75.4))
                .andExpect(jsonPath("$.average7dKg").value(75.4));
        mvc.perform(get("/api/v1/body-weight").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.days.length()").value(30))
                .andExpect(jsonPath("$.days[29].kg").value(75.4));
    }

    @Test
    void eachClientSeesOnlyTheirOwnWeight() throws Exception {
        log(logIn("CLIENT"), TODAY, "75.4");

        mvc.perform(get("/api/v1/body-weight").header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(jsonPath("$.days[29].kg").doesNotExist());
    }

    @Test
    void explainsInvalidInputWithStableCodes() throws Exception {
        String token = logIn("CLIENT");

        log(token, TODAY, "7.5").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("metrics.weight.invalid"));
        log(token, TODAY.plusDays(5), "75").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("metrics.date.invalid"));
        mvc.perform(get("/api/v1/body-weight").param("from", TODAY.toString())
                        .param("to", TODAY.minusDays(1).toString()).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("metrics.range.invalid"));
    }

    @Test
    void bodyWeightIsForClientsOnly() throws Exception {
        log(logIn("COACH"), TODAY, "75").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/body-weight")).andExpect(status().isUnauthorized());
    }

    private ResultActions log(String token, LocalDate date, String kg) throws Exception {
        return mvc.perform(post("/api/v1/body-weight").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"date": "%s", "kg": %s}""".formatted(date, kg)));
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
