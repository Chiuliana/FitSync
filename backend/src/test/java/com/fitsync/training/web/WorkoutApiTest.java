package com.fitsync.training.web;

import static org.hamcrest.Matchers.hasSize;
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

/**
 * FR-05, FR-02 and NFR-02 over real HTTP: a client starts a workout, adds an exercise and logs sets; only clients may
 * log, and only their own workouts. Users are registered and logged in through the public API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WorkoutApiTest {

    private static final String WORKOUTS = "/api/v1/workouts";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded, barbell, 2.5 kg step

    @Autowired
    MockMvc mvc;

    private String logIn(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions postJson(String token, String url, String json) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String startWorkout(String token) throws Exception {
        String body = postJson(token, WORKOUTS, "{}").andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    /** Adds the bench press to the workout and returns its id inside the workout. */
    private String addBench(String token, String workoutId) throws Exception {
        String body = postJson(token, WORKOUTS + "/" + workoutId + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.exercises[-1].id");
    }

    private ResultActions addSet(String token, String workoutId, String sessionExerciseId, String setJson)
            throws Exception {
        return postJson(token, WORKOUTS + "/" + workoutId + "/sets",
                "{\"sessionExerciseId\": \"%s\", %s}".formatted(sessionExerciseId, setJson));
    }

    @Test
    void aClientLogsAWholeWorkout() throws Exception {
        String ana = logIn("CLIENT");

        String created = postJson(ana, WORKOUTS, """
                {"notes": "Push day"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith(WORKOUTS + "/")))
                .andExpect(jsonPath("$.notes").value("Push day"))
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.exercises", hasSize(0)))
                .andReturn().getResponse().getContentAsString();
        String workoutId = JsonPath.read(created, "$.id");

        postJson(ana, WORKOUTS + "/" + workoutId + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].exerciseId").value(BENCH));
        String bench = JsonPath.read(mvc.perform(get(WORKOUTS + "/" + workoutId)
                .header("Authorization", "Bearer " + ana)).andReturn().getResponse().getContentAsString(),
                "$.exercises[0].id");

        addSet(ana, workoutId, bench, "\"reps\": 10, \"weightKg\": 40, \"warmup\": true")
                .andExpect(status().isCreated());
        addSet(ana, workoutId, bench, "\"reps\": 5, \"weightKg\": 80, \"rpe\": 8.5")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(2)));

        mvc.perform(get(WORKOUTS + "/" + workoutId).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").doesNotExist())
                .andExpect(jsonPath("$.exercises[0].sets[0].warmup").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].rpe").doesNotExist())
                .andExpect(jsonPath("$.exercises[0].sets[1].reps").value(5))
                .andExpect(jsonPath("$.exercises[0].sets[1].weightKg").value(80.0))
                .andExpect(jsonPath("$.exercises[0].sets[1].rpe").value(8.5));
    }

    @Test
    void aWorkoutCanBeStartedWithoutABody() throws Exception {
        mvc.perform(post(WORKOUTS).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes").doesNotExist());
    }

    @Test
    void anInvalidSetIsExplainedWithAStableCodeAndNotSaved() throws Exception {
        String ana = logIn("CLIENT");
        String workoutId = startWorkout(ana);
        String bench = addBench(ana, workoutId);

        addSet(ana, workoutId, bench, "\"reps\": 5, \"weightKg\": 81, \"rpe\": 8")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.set.weight-step"));
        addSet(ana, workoutId, bench, "\"reps\": 5, \"weightKg\": 80")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.set.rpe.required"));

        mvc.perform(get(WORKOUTS + "/" + workoutId).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(0)));
    }

    @Test
    void anUnknownCatalogueExerciseIsABadRequest() throws Exception {
        String ana = logIn("CLIENT");

        postJson(ana, WORKOUTS + "/" + startWorkout(ana) + "/exercises", """
                {"exerciseId": "%s"}""".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.exercise.not-found"));
    }

    @Test
    void anotherClientsWorkoutIsNotFound() throws Exception {
        String ana = logIn("CLIENT");
        String bob = logIn("CLIENT");
        String anasWorkout = startWorkout(ana);
        String bench = addBench(ana, anasWorkout);

        mvc.perform(get(WORKOUTS + "/" + anasWorkout).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.workout.not-found"));
        addSet(bob, anasWorkout, bench, "\"reps\": 5, \"weightKg\": 80, \"rpe\": 8")
                .andExpect(status().isNotFound());
        postJson(bob, WORKOUTS + "/" + anasWorkout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyClientsLogWorkouts() throws Exception {
        String coach = logIn("COACH");

        postJson(coach, WORKOUTS, "{}").andExpect(status().isForbidden());
        mvc.perform(get(WORKOUTS + "/" + UUID.randomUUID()).header("Authorization", "Bearer " + coach))
                .andExpect(status().isForbidden());
    }

    @Test
    void workoutsNeedAToken() throws Exception {
        mvc.perform(post(WORKOUTS)).andExpect(status().isUnauthorized());
        mvc.perform(get(WORKOUTS + "/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
    }
    @Test
    void theHistoryListsOnlyTheClientsOwnCompletedWorkoutsNewestFirstWithTheirSets() throws Exception {
        String ana = logIn("CLIENT");
        String bob = logIn("CLIENT");
        String first = startWorkout(ana);
        addSet(ana, first, addBench(ana, first), "\"reps\": 8, \"weightKg\": 60, \"rpe\": 8");
        postJson(ana, WORKOUTS + "/" + first + "/complete", "{}").andExpect(status().isOk());
        String second = startWorkout(ana);
        addSet(ana, second, addBench(ana, second), "\"reps\": 8, \"weightKg\": 62.5, \"rpe\": 8");
        postJson(ana, WORKOUTS + "/" + second + "/complete", "{}").andExpect(status().isOk());
        startWorkout(ana);                                                         // still in progress: not listed

        mvc.perform(get(WORKOUTS).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].exercises[0].sets[0].weightKg").value(62.5))
                .andExpect(jsonPath("$[1].id").value(first));
        mvc.perform(get(WORKOUTS).header("Authorization", "Bearer " + bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
