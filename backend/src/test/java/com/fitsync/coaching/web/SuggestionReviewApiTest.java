package com.fitsync.coaching.web;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * FR-18 end to end, the heart of the demo flow (specification, section 12): the client completes a workout, the
 * engine proposes the next target, the client's coach finds it in the queue and modifies it, and the client's next
 * workout shows the coach's numbers. Coaching reaches Training only through {@code training.contracts}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SuggestionReviewApiTest {

    private static final String BENCH = "e0000000-0000-0000-0000-000000000002"; // seeded, 2.5 kg step
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void theCoachModifiesASuggestionAndTheClientSeesTheCoachsNumbers() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        completeBenchWorkout(ana);
        String suggestion = JsonPath.read(body(mvc.perform(get("/api/v1/coach/suggestions")
                .header("Authorization", "Bearer " + maria.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clientEmail").value(ana.email()))
                .andExpect(jsonPath("$[0].exerciseName").value("Barbell Bench Press"))
                .andExpect(jsonPath("$[0].status").value("PROPOSED"))), "$[0].id");

        review(maria, ana, suggestion, """
                {"decision": "MODIFY", "weightKg": 77.5, "targetReps": 6}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MODIFIED"))
                .andExpect(jsonPath("$.proposedWeightKg").value(80.0))
                .andExpect(jsonPath("$.weightKg").value(77.5));

        mvc.perform(get("/api/v1/exercises/" + BENCH + "/suggestion").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.status").value("MODIFIED"))
                .andExpect(jsonPath("$.weightKg").value(77.5))
                .andExpect(jsonPath("$.targetReps").value(6))
                .andExpect(jsonPath("$.proposedWeightKg").value(80.0));
        mvc.perform(get("/api/v1/coach/suggestions").header("Authorization", "Bearer " + maria.token()))
                .andExpect(jsonPath("$.length()").value(0));                     // nothing left to review
        review(maria, ana, suggestion, """
                {"decision": "BLOCK"}""").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.suggestion.already-reviewed"));

        completeBenchWorkout(ana);                                            // the next workout: a new proposal
        mvc.perform(get("/api/v1/coach/suggestions").header("Authorization", "Bearer " + maria.token()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(not(suggestion)));
        review(maria, ana, suggestion, """
                {"decision": "APPROVE"}""").andExpect(status().isConflict());   // the old one stays as reviewed
    }

    @Test
    void aBlockedSuggestionLeavesTheNextWorkoutEmpty() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        completeBenchWorkout(ana);
        String suggestion = latestSuggestion(ana);

        review(maria, ana, suggestion, """
                {"decision": "BLOCK"}""").andExpect(status().isOk());

        mvc.perform(get("/api/v1/exercises/" + BENCH + "/suggestion").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.weightKg").doesNotExist());
    }

    @Test
    void onlyTheClientsCoachReviewsAndTheRulesAreChecked() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        var stranger = register("CLIENT");
        completeBenchWorkout(ana);
        String suggestion = latestSuggestion(ana);

        review(register("COACH"), ana, suggestion, """
                {"decision": "APPROVE"}""").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.client.not-coached"));
        review(maria, stranger, suggestion, """
                {"decision": "APPROVE"}""").andExpect(status().isNotFound());
        review(maria, ana, UUID.randomUUID().toString(), """
                {"decision": "APPROVE"}""").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("training.suggestion.unknown"));
        review(maria, ana, suggestion, """
                {"decision": "MAYBE"}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.suggestion.decision-unknown"));
        review(maria, ana, suggestion, """
                {"decision": "MODIFY", "weightKg": 81, "targetReps": 5}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.set.weight-step"));
        review(ana, ana, suggestion, """
                {"decision": "APPROVE"}""").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/coach/suggestions").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isForbidden());

        review(maria, ana, suggestion, """
                {"decision": "APPROVE"}""").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    private ResultActions review(Account coach, Account client, String suggestion, String json) throws Exception {
        return mvc.perform(put("/api/v1/clients/" + client.id() + "/suggestions/" + suggestion)
                .header("Authorization", "Bearer " + coach.token())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String latestSuggestion(Account client) throws Exception {
        return JsonPath.read(body(mvc.perform(get("/api/v1/exercises/" + BENCH + "/suggestion")
                .header("Authorization", "Bearer " + client.token()))), "$.id");
    }

    /** Two working sets of 5 bench presses at 80 kg, RPE 8, completed: the engine proposes a target. */
    private void completeBenchWorkout(Account client) throws Exception {
        String workout = JsonPath.read(body(send(client, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(client, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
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
