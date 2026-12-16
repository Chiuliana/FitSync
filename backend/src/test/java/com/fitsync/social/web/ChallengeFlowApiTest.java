package com.fitsync.social.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.social.application.AdvanceChallengesCommand;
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
 * FR-22 end to end, the last stop of the demo flow ("challenge with a friend"): the scheduled job starts the challenge,
 * and a workout completed in Training is counted in Social through the public {@code WorkoutCompleted} event.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChallengeFlowApiTest {

    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    @Autowired
    CommandDispatcher commands;

    record Account(String id, String email, String token) {
    }

    @Test
    void aWorkoutCompletedInTrainingCountsInTheChallenge() throws Exception {
        var ana = register();
        var dan = friendOf(ana);
        String id = JsonPath.read(body(send(ana, "/api/v1/challenges", """
                {"workouts": 2, "days": 7, "startDate": "%s"}""".formatted(LocalDate.now(ZoneOffset.UTC)))), "$.id");
        send(ana, "/api/v1/challenges/" + id + "/invitations", """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());
        send(dan, "/api/v1/challenges/" + id + "/join", null).andExpect(status().isOk());

        completeBenchWorkout(dan);                                  // the first day, before the hourly job: it counts
        challengeOf(dan, id).andExpect(jsonPath("$[0].status").value("INVITING"))
                .andExpect(jsonPath("$[0].participants[1].workouts").value(1));

        commands.dispatch(new AdvanceChallengesCommand());                          // what the job does each hour
        challengeOf(dan, id).andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].participants[1].workouts").value(1));     // kept

        completeBenchWorkout(dan);
        completeBenchWorkout(ana);
        challengeOf(ana, id)
                .andExpect(jsonPath("$[0].participants[0].workouts").value(1))
                .andExpect(jsonPath("$[0].participants[0].reachedGoal").value(false))
                .andExpect(jsonPath("$[0].participants[1].workouts").value(2))
                .andExpect(jsonPath("$[0].participants[1].reachedGoal").value(true));
    }

    /** The viewer's only challenge (every test user is new, so their list holds just this one). */
    private ResultActions challengeOf(Account viewer, String id) throws Exception {
        return mvc.perform(get("/api/v1/challenges").header("Authorization", "Bearer " + viewer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
    }

    private void completeBenchWorkout(Account client) throws Exception {
        String workout = JsonPath.read(body(send(client, WORKOUTS, "{}")), "$.id");
        String bench = JsonPath.read(body(send(client, WORKOUTS + "/" + workout + "/exercises", """
                {"exerciseId": "%s"}""".formatted(BENCH))), "$.exercises[0].id");
        send(client, WORKOUTS + "/" + workout + "/sets", """
                {"sessionExerciseId": "%s", "reps": 5, "weightKg": 80, "rpe": 8}""".formatted(bench))
                .andExpect(status().isCreated());
        send(client, WORKOUTS + "/" + workout + "/complete", null).andExpect(status().isOk());
    }

    private Account friendOf(Account client) throws Exception {
        var friend = register();
        String id = JsonPath.read(body(send(client, "/api/v1/friends", """
                {"email": "%s"}""".formatted(friend.email()))), "$.id");
        mvc.perform(put("/api/v1/friends/" + id).header("Authorization", "Bearer " + friend.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"answer": "ACCEPT"}""")).andExpect(status().isOk());
        return friend;
    }

    private Account register() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String credentials = """
                {"email": "%s", "password": "gym-2026", "role": "CLIENT"}""".formatted(email);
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
