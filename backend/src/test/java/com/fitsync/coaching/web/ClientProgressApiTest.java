package com.fitsync.coaching.web;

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

/**
 * FR-18 end to end: the coach reads a client's progress, put together from Training (workouts, suggestions) and
 * Body Metrics (weight) through their public contracts; only the client's active coach may.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClientProgressApiTest {

    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void theCoachSeesTheClientsWorkoutsWeightAndSuggestions() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        completeBenchWorkout(ana);
        send(ana, "/api/v1/body-weight", """
                {"date": "%s", "kg": 64.2}""".formatted(LocalDate.now(ZoneOffset.UTC)))
                .andExpect(status().is2xxSuccessful());

        progress(maria, ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.clientEmail").value(ana.email()))
                .andExpect(jsonPath("$.coachedSince").exists())
                .andExpect(jsonPath("$.bodyWeight.kg").value(64.2))
                .andExpect(jsonPath("$.workoutsLast7Days").value(1))
                .andExpect(jsonPath("$.weeklyVolume.length()").value(12))
                .andExpect(jsonPath("$.weeklyVolume[11].workouts").value(1))
                .andExpect(jsonPath("$.weeklyVolume[11].volumeKg").value(800.0))     // 2 × 5 × 80
                .andExpect(jsonPath("$.recentWorkouts.length()").value(1))
                .andExpect(jsonPath("$.recentWorkouts[0].workingSets").value(2))
                .andExpect(jsonPath("$.suggestionsToReview").value(1));
    }

    @Test
    void aNewClientHasAnEmptyProgress() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);

        progress(maria, ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.bodyWeight").isEmpty())
                .andExpect(jsonPath("$.workoutsLast7Days").value(0))
                .andExpect(jsonPath("$.weeklyVolume[11].volumeKg").value(0))
                .andExpect(jsonPath("$.suggestionsToReview").value(0));
    }

    @Test
    void onlyTheClientsCoachSeesIt() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);

        progress(register("COACH"), ana).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.client.not-coached"));
        progress(maria, register("CLIENT")).andExpect(status().isNotFound());
        progress(ana, ana).andExpect(status().isForbidden());
    }

    private ResultActions progress(Account coach, Account client) throws Exception {
        return mvc.perform(get("/api/v1/coach/clients/" + client.id() + "/progress")
                .header("Authorization", "Bearer " + coach.token()));
    }

    private void completeBenchWorkout(Account client) throws Exception {
        String workout = JsonPath.read(body(send(client, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(client, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
        send(client, WORKOUTS + "/" + workout + "/sets", """
                {"sessionExerciseId": "%s", "reps": 8, "weightKg": 40, "warmup": true}""".formatted(bench))
                .andExpect(status().isCreated());                                   // a warm-up: not counted
        for (int set = 0; set < 2; set++) {
            send(client, WORKOUTS + "/" + workout + "/sets", """
                    {"sessionExerciseId": "%s", "reps": 5, "weightKg": 80, "rpe": 8}""".formatted(bench))
                    .andExpect(status().isCreated());
        }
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
