package com.fitsync.training.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.PersonalRecordAchieved;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.Weight;
import com.jayway.jsonpath.JsonPath;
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
 * FR-08 end to end: completing workouts over HTTP makes the real dispatcher deliver {@code WorkoutCompleted} to the
 * {@code PersonalRecordDetector} observer, which keeps the record and publishes {@link PersonalRecordAchieved}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class ExerciseHistoryApiTest {

    private static final String WORKOUTS = "/api/v1/workouts";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded, barbell, 2.5 kg step
    private static final String HISTORY = "/api/v1/exercises/" + BENCH + "/history";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationEvents applicationEvents;

    @Test
    void completedWorkoutsBuildTheHistoryAndTheRecord() throws Exception {
        String ana = logIn("CLIENT");
        String first = completeBenchWorkout(ana, "80");

        mvc.perform(get(HISTORY).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workouts", hasSize(1)))
                .andExpect(jsonPath("$.maxWeight.weightKg").value(80.0))
                .andExpect(jsonPath("$.maxWeight.workoutId").value(first));
        assertThat(applicationEvents.stream(PersonalRecordAchieved.class)).isEmpty();   // the first one is quiet

        String second = completeBenchWorkout(ana, "82.5");

        mvc.perform(get(HISTORY).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.workouts", hasSize(2)))
                .andExpect(jsonPath("$.workouts[0].workoutId").value(second))
                .andExpect(jsonPath("$.workouts[0].sets[0].weightKg").value(82.5))
                .andExpect(jsonPath("$.workouts[1].workoutId").value(first))
                .andExpect(jsonPath("$.maxWeight.weightKg").value(82.5))
                .andExpect(jsonPath("$.maxWeight.workoutId").value(second))
                .andExpect(jsonPath("$.estimatedOneRepMax.weightKg").isNumber())
                .andExpect(jsonPath("$.bestVolume.weightKg").isNumber());
        assertThat(applicationEvents.stream(PersonalRecordAchieved.class)
                .filter(event -> event.kind() == RecordKind.MAX_WEIGHT)).singleElement().satisfies(event -> {
            assertThat(event.previous()).isEqualTo(RecordValue.of("80"));
            assertThat(event.achieved()).isEqualTo(RecordValue.of("82.5"));
            assertThat(event.sessionId().value().toString()).isEqualTo(second);
        });
    }

    @Test
    void aWorkoutInProgressIsNotHistoryYet() throws Exception {
        String ana = logIn("CLIENT");
        String workout = startWorkoutWithBenchSet(ana, "80");

        mvc.perform(get(HISTORY).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workouts", hasSize(0)))
                .andExpect(jsonPath("$.maxWeight").doesNotExist());
        assertThat(workout).isNotBlank();
    }

    @Test
    void eachClientSeesOnlyTheirOwnHistory() throws Exception {
        completeBenchWorkout(logIn("CLIENT"), "80");

        mvc.perform(get(HISTORY).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(jsonPath("$.workouts", hasSize(0)))
                .andExpect(jsonPath("$.maxWeight").doesNotExist());
    }

    @Test
    void anUnknownExerciseIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/exercises/" + UUID.randomUUID() + "/history")
                        .header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.exercise.not-found"));
    }

    @Test
    void onlyClientsHaveAHistory() throws Exception {
        mvc.perform(get(HISTORY).header("Authorization", "Bearer " + logIn("COACH")))
                .andExpect(status().isForbidden());
        mvc.perform(get(HISTORY)).andExpect(status().isUnauthorized());
    }

    // --- helpers

    private String completeBenchWorkout(String token, String kg) throws Exception {
        String workout = startWorkoutWithBenchSet(token, kg);
        send(token, WORKOUTS + "/" + workout + "/complete", null).andExpect(status().isOk());
        return workout;
    }

    private String startWorkoutWithBenchSet(String token, String kg) throws Exception {
        String workout = JsonPath.read(body(send(token, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(token, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
        send(token, WORKOUTS + "/" + workout + "/sets", """
                {"sessionExerciseId": "%s", "reps": 5, "weightKg": %s, "rpe": 8}""".formatted(bench, kg))
                .andExpect(status().isCreated());
        return workout;
    }

    private String logIn(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(body(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials))), "$.accessToken");
    }

    private ResultActions send(String token, String url, String json) throws Exception {
        var request = post(url).header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
