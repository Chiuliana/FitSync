package com.fitsync.training.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-07 over real HTTP and a real database: every call is a separate request, so undo and redo work only because the
 * history is saved with the workout.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UndoRedoApiTest {

    private static final String WORKOUTS = "/api/v1/workouts";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded, barbell, 2.5 kg step

    @Autowired
    MockMvc mvc;

    private String ana;
    private String workout;
    private String bench;

    @BeforeEach
    void setUp() throws Exception {
        ana = logIn("CLIENT");
        workout = WORKOUTS + "/" + JsonPath.read(body(send(ana, post(WORKOUTS), "{}")), "$.id");
        bench = JsonPath.read(body(send(ana, post(workout + "/exercises"), """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
    }

    @Test
    void aClientUndoesAndRedoesTheLatestSet() throws Exception {
        String setId = logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(ana, post(workout + "/undo"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(0)))
                .andExpect(jsonPath("$.canUndo").value(false))
                .andExpect(jsonPath("$.canRedo").value(true));

        send(ana, post(workout + "/redo"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].id").value(setId))
                .andExpect(jsonPath("$.canUndo").value(true))
                .andExpect(jsonPath("$.canRedo").value(false));
    }

    @Test
    void aClientEditsASetAndCanUndoTheEdit() throws Exception {
        String setId = logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(ana, put(workout + "/sets/" + setId), """
                {"reps": 5, "weightKg": 800, "rpe": 8}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].id").value(setId))
                .andExpect(jsonPath("$.exercises[0].sets[0].weightKg").value(800.0));

        send(ana, post(workout + "/undo"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].weightKg").value(80.0));
    }

    @Test
    void anInvalidEditIsExplainedAndChangesNothing() throws Exception {
        String setId = logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(ana, put(workout + "/sets/" + setId), """
                {"reps": 5, "weightKg": 81, "rpe": 8}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.set.weight-step"));

        mvc.perform(get(workout).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.exercises[0].sets[0].weightKg").value(80.0));
    }

    @Test
    void aClientRemovesASetAndUndoPutsItBackInPlace() throws Exception {
        String warmup = logSet("\"reps\": 10, \"weightKg\": 40, \"warmup\": true");
        logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(ana, delete(workout + "/sets/" + warmup), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(1)));

        send(ana, post(workout + "/undo"), null)
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(2)))
                .andExpect(jsonPath("$.exercises[0].sets[0].id").value(warmup));
    }

    @Test
    void nothingToUndoOrRedoIsAConflict() throws Exception {
        send(ana, post(workout + "/undo"), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.workout.nothing-to-undo"));
        send(ana, post(workout + "/redo"), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.workout.nothing-to-redo"));
    }

    @Test
    void anUnknownSetIsNotFound() throws Exception {
        send(ana, delete(workout + "/sets/" + UUID.randomUUID()), null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.workout.set-not-found"));
    }

    @Test
    void anotherClientCannotUndoOrChangeTheWorkout() throws Exception {
        String setId = logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");
        String bob = logIn("CLIENT");

        send(bob, post(workout + "/undo"), null).andExpect(status().isNotFound());
        send(bob, delete(workout + "/sets/" + setId), null).andExpect(status().isNotFound());
        send(bob, put(workout + "/sets/" + setId), """
                {"reps": 5, "weightKg": 80, "rpe": 9}""").andExpect(status().isNotFound());

        mvc.perform(get(workout).header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(1)))
                .andExpect(jsonPath("$.canUndo").value(true));
    }

    @Test
    void onlyClientsUndo() throws Exception {
        send(logIn("COACH"), post(workout + "/undo"), null).andExpect(status().isForbidden());
        mvc.perform(post(workout + "/undo")).andExpect(status().isUnauthorized());
    }

    // --- helpers

    private String logIn(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(body(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials))), "$.accessToken");
    }

    private ResultActions send(String token,
                               org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String json) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    /** Logs a set of the bench press and returns its id. */
    private String logSet(String setJson) throws Exception {
        return JsonPath.read(body(send(ana, post(workout + "/sets"),
                "{\"sessionExerciseId\": \"%s\", %s}".formatted(bench, setJson))), "$.exercises[0].sets[-1].id");
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
