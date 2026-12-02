package com.fitsync.training.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.WorkoutCompleted;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
 * FR-05 over real HTTP and a real database: completing a workout, and the {@link WorkoutCompleted} event travelling
 * through the real {@code DomainEventDispatcher}. {@code @RecordApplicationEvents} captures the events the dispatcher
 * hands to Spring's event bus, the transport the observers listen on.
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class CompleteWorkoutApiTest {

    private static final String WORKOUTS = "/api/v1/workouts";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationEvents applicationEvents;

    private String ana;
    private String workout;
    private String bench;

    @BeforeEach
    void setUp() throws Exception {
        ana = logIn("CLIENT");
        workout = WORKOUTS + "/" + JsonPath.read(body(send(ana, WORKOUTS, "{}")), "$.id");
        bench = JsonPath.read(body(send(ana, workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
    }

    @Test
    void aClientCompletesAWorkoutAndTheEventIsPublished() throws Exception {
        logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(ana, workout + "/complete", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.canUndo").value(false));

        assertThat(applicationEvents.stream(WorkoutCompleted.class)).singleElement().satisfies(event -> {
            assertThat(workout).endsWith(event.sessionId().value().toString());
            assertThat(event.exercises()).extracting(id -> id.value().toString()).containsExactly(BENCH);
        });
    }

    @Test
    void aCompletedWorkoutCanNoLongerChange() throws Exception {
        logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");
        send(ana, workout + "/complete", null).andExpect(status().isOk());

        send(ana, workout + "/complete", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.workout.completed"));
        logSetRequest("\"reps\": 5, \"weightKg\": 80, \"rpe\": 9")
                .andExpect(status().isConflict());
        send(ana, workout + "/undo", null).andExpect(status().isConflict());
        assertThat(applicationEvents.stream(WorkoutCompleted.class)).hasSize(1);
    }

    @Test
    void aWorkoutWithoutAWorkingSetCannotBeCompleted() throws Exception {
        logSet("\"reps\": 10, \"weightKg\": 40, \"warmup\": true");

        send(ana, workout + "/complete", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.workout.no-working-set"));
        assertThat(applicationEvents.stream(WorkoutCompleted.class)).isEmpty();
    }

    @Test
    void anotherClientCannotCompleteTheWorkout() throws Exception {
        logSet("\"reps\": 5, \"weightKg\": 80, \"rpe\": 8");

        send(logIn("CLIENT"), workout + "/complete", null).andExpect(status().isNotFound());
        send(logIn("COACH"), workout + "/complete", null).andExpect(status().isForbidden());
        assertThat(applicationEvents.stream(WorkoutCompleted.class)).isEmpty();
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

    private ResultActions send(String token, String url, String json) throws Exception {
        var request = post(url).header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private ResultActions logSetRequest(String setJson) throws Exception {
        return send(ana, workout + "/sets", "{\"sessionExerciseId\": \"%s\", %s}".formatted(bench, setJson));
    }

    private void logSet(String setJson) throws Exception {
        logSetRequest(setJson).andExpect(status().isCreated());
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
