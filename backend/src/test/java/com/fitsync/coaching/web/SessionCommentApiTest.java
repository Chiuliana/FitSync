package com.fitsync.coaching.web;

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
import org.springframework.test.web.servlet.ResultActions;

/** FR-18 end to end: the active coach comments on a client's completed workout, and the client reads it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SessionCommentApiTest {

    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void theCoachCommentsAndTheClientReadsIt() throws Exception {
        var coach = register("COACH");
        var client = clientOf(coach);
        String workout = completeBenchWorkout(client);

        send(coach, comments(client, workout), """
                {"text": "  Great depth on the squats.  "}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("Great depth on the squats."))
                .andExpect(jsonPath("$.coachEmail").value(coach.email()));

        mvc.perform(get("/api/v1/me/session-comments").header("Authorization", "Bearer " + client.token()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].workoutId").value(workout));
        mvc.perform(get("/api/v1/coach/clients/" + client.id() + "/comments")
                        .header("Authorization", "Bearer " + coach.token()))
                .andExpect(jsonPath("$[0].text").value("Great depth on the squats."));
    }

    @Test
    void onlyTheActiveCoachOnTheClientsOwnCompletedWorkoutWithAText() throws Exception {
        var coach = register("COACH");
        var client = clientOf(coach);
        String workout = completeBenchWorkout(client);

        send(register("COACH"), comments(client, workout), """
                {"text": "Hi"}""").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.client.not-coached"));
        var other = clientOf(coach);
        send(coach, comments(other, workout), """
                {"text": "Hi"}""").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.workout.not-found"));
        send(coach, comments(client, UUID.randomUUID().toString()), """
                {"text": "Hi"}""").andExpect(status().isNotFound());
        send(coach, comments(client, workout), """
                {"text": "   "}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.comment.invalid"));
        send(client, comments(client, workout), """
                {"text": "Hi"}""").andExpect(status().isForbidden());
    }

    private static String comments(Account client, String workout) {
        return "/api/v1/coach/clients/" + client.id() + "/workouts/" + workout + "/comments";
    }

    private String completeBenchWorkout(Account client) throws Exception {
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
        return workout;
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
