package com.fitsync.metrics.web;

import static org.hamcrest.Matchers.nullValue;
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

/** FR-14 end to end: body measurements per day, completed later the same day, each client's own. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BodyMeasurementApiTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);
    private static final String URL = "/api/v1/body-measurements";

    @Autowired
    MockMvc mvc;

    @Test
    void logsADayCompletesItLaterAndListsTheNewestFirst() throws Exception {
        String ana = logIn("CLIENT");
        log(ana, """
                {"date": "%s", "waistCm": 84.0, "chestCm": 98}""".formatted(TODAY.minusDays(7)))
                .andExpect(status().isOk());
        log(ana, """
                {"date": "%s", "waistCm": 82.54}""".formatted(TODAY)).andExpect(status().isOk())
                .andExpect(jsonPath("$.waistCm").value(82.5))
                .andExpect(jsonPath("$.armCm").value(nullValue()));
        log(ana, """
                {"date": "%s", "armCm": 33}""".formatted(TODAY)).andExpect(status().isOk())
                .andExpect(jsonPath("$.waistCm").value(82.5))                    // kept from the morning
                .andExpect(jsonPath("$.armCm").value(33.0));

        mvc.perform(get(URL).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].date").value(TODAY.toString()))
                .andExpect(jsonPath("$[1].chestCm").value(98.0));
        mvc.perform(get(URL).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(jsonPath("$.length()").value(0));                     // somebody else sees nothing
    }

    @Test
    void refusesAnEmptyDayAnImpossibleValueAndCoaches() throws Exception {
        String ana = logIn("CLIENT");
        log(ana, """
                {"date": "%s"}""".formatted(TODAY)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("metrics.measurement.empty"));
        log(ana, """
                {"date": "%s", "waistCm": 5}""".formatted(TODAY)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("metrics.measurement.invalid"));
        log(logIn("COACH"), """
                {"date": "%s", "waistCm": 80}""".formatted(TODAY)).andExpect(status().isForbidden());
    }

    private ResultActions log(String token, String json) throws Exception {
        return mvc.perform(post(URL).header("Authorization", "Bearer " + token)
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
