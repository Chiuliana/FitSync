package com.fitsync.training.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggested;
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
 * FR-09 end to end (specification, section 7, the flow): completing a workout over HTTP makes the real dispatcher
 * deliver {@code WorkoutCompleted} to the {@code ProgressionSuggestionHandler} observer, which runs the engine, saves
 * the suggestion and publishes {@link ProgressionSuggested}; the next workout reads it from
 * {@code GET /exercises/{id}/suggestion}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class SuggestionApiTest {

    private static final String WORKOUTS = "/api/v1/workouts";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded, compound, 2.5 kg step
    private static final String SUGGESTION = "/api/v1/exercises/" + BENCH + "/suggestion";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationEvents applicationEvents;

    @Test
    void twoGoodWorkoutsInARowEarnAHeavierWeight() throws Exception {
        String ana = logIn("CLIENT");

        String first = completeBenchWorkout(ana, "80");
        mvc.perform(get(SUGGESTION).header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(80.0))
                .andExpect(jsonPath("$.targetReps").value(5))
                .andExpect(jsonPath("$.reason").value("HOLD"))
                .andExpect(jsonPath("$.status").value("PROPOSED"))
                .andExpect(jsonPath("$.workoutId").value(first));

        String second = completeBenchWorkout(ana, "80");
        mvc.perform(get(SUGGESTION).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.weightKg").value(82.5))
                .andExpect(jsonPath("$.targetReps").value(5))
                .andExpect(jsonPath("$.reason").value("INCREASE"))
                .andExpect(jsonPath("$.status").value("PROPOSED"))
                .andExpect(jsonPath("$.workoutId").value(second));

        assertThat(applicationEvents.stream(ProgressionSuggested.class)).hasSize(2).last().satisfies(event -> {
            assertThat(event.target().weight()).isEqualTo(Weight.of("82.5"));
            assertThat(event.target().reason()).isEqualTo(ProgressionReason.INCREASE);
        });
    }

    @Test
    void anExerciseNotCompletedYetHasNoSuggestion() throws Exception {
        mvc.perform(get(SUGGESTION).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.suggestion.not-found"));
    }

    @Test
    void eachClientSeesOnlyTheirOwnSuggestion() throws Exception {
        completeBenchWorkout(logIn("CLIENT"), "80");

        mvc.perform(get(SUGGESTION).header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void anUnknownExerciseIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/exercises/" + UUID.randomUUID() + "/suggestion")
                        .header("Authorization", "Bearer " + logIn("CLIENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.exercise.not-found"));
    }

    @Test
    void onlyClientsHaveSuggestions() throws Exception {
        mvc.perform(get(SUGGESTION).header("Authorization", "Bearer " + logIn("COACH")))
                .andExpect(status().isForbidden());
        mvc.perform(get(SUGGESTION)).andExpect(status().isUnauthorized());
    }

    // --- helpers

    /** A workout with two working sets of 5 bench presses at {@code kg}, RPE 8, completed. */
    private String completeBenchWorkout(String token, String kg) throws Exception {
        String workout = JsonPath.read(body(send(token, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(token, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
        for (int set = 0; set < 2; set++) {
            send(token, WORKOUTS + "/" + workout + "/sets", """
                    {"sessionExerciseId": "%s", "reps": 5, "weightKg": %s, "rpe": 8}""".formatted(bench, kg))
                    .andExpect(status().isCreated());
        }
        send(token, WORKOUTS + "/" + workout + "/complete", null).andExpect(status().isOk());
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
