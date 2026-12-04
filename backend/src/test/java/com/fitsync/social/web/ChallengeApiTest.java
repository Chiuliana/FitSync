package com.fitsync.social.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** FR-22 end to end: a challenge between friends over HTTP, from creation to joining or cancelling. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChallengeApiTest {

    private static final String START = LocalDate.now(ZoneOffset.UTC).plusDays(3).toString();

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void anaChallengesDanWhoJoins() throws Exception {
        var ana = register("CLIENT");
        var dan = friendOf(ana);

        String id = JsonPath.read(body(create(ana, 12, 30, START)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.type").value("WORKOUT_COUNT"))
                .andExpect(jsonPath("$.workouts").value(12))
                .andExpect(jsonPath("$.endDate").value(LocalDate.parse(START).plusDays(29).toString()))
                .andExpect(jsonPath("$.participants.length()").value(1))), "$.id");

        invite(ana, id, dan.id()).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVITING"))
                .andExpect(jsonPath("$.participants[1].email").value(dan.email()))
                .andExpect(jsonPath("$.participants[1].status").value("INVITED"));
        challenges(dan).andExpect(jsonPath("$[0].id").value(id));                  // Dan sees the invitation

        action(dan, id, "join").andExpect(status().isOk())
                .andExpect(jsonPath("$.participants[1].status").value("JOINED"))
                .andExpect(jsonPath("$.participants[1].workouts").value(0));
        challenges(ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].participants[1].status").value("JOINED"));
    }

    @Test
    void theRulesAreCheckedWithStableCodes() throws Exception {
        var ana = register("CLIENT");
        var dan = friendOf(ana);
        var eve = register("CLIENT");

        create(ana, 0, 30, START).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.challenge.goal-invalid"));
        create(ana, 12, 30, "2020-01-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.challenge.start-in-past"));
        String id = JsonPath.read(body(create(ana, 12, 30, START)), "$.id");

        invite(ana, id, eve.id()).andExpect(status().isBadRequest())               // not a friend
                .andExpect(jsonPath("$.code").value("social.challenge.not-friend"));
        action(dan, id, "join").andExpect(status().isNotFound())                   // not invited yet
                .andExpect(jsonPath("$.code").value("social.challenge.not-found"));
        invite(ana, id, dan.id()).andExpect(status().isOk());
        invite(ana, id, dan.id()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("social.challenge.already-invited"));
        action(dan, id, "cancel").andExpect(status().isForbidden())                // only Ana cancels
                .andExpect(jsonPath("$.code").value("social.challenge.not-creator"));

        action(ana, id, "cancel").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        action(dan, id, "join").andExpect(status().isConflict())                   // the stage decides
                .andExpect(jsonPath("$.code").value("social.challenge.join-closed"));
        action(eve, id, "join").andExpect(status().isNotFound());
    }

    @Test
    void challengesAreForClientsOnly() throws Exception {
        var coach = register("COACH");

        challenges(coach).andExpect(status().isForbidden());
        create(coach, 12, 30, START).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/challenges")).andExpect(status().isUnauthorized());
    }

    private ResultActions create(Account who, int workouts, int days, String startDate) throws Exception {
        return send(who, "/api/v1/challenges", """
                {"workouts": %d, "days": %d, "startDate": "%s"}""".formatted(workouts, days, startDate));
    }

    private ResultActions invite(Account who, String challengeId, String friendId) throws Exception {
        return send(who, "/api/v1/challenges/" + challengeId + "/invitations", """
                {"friendId": "%s"}""".formatted(friendId));
    }

    private ResultActions action(Account who, String challengeId, String action) throws Exception {
        return send(who, "/api/v1/challenges/" + challengeId + "/" + action, null);
    }

    private ResultActions challenges(Account who) throws Exception {
        return mvc.perform(get("/api/v1/challenges").header("Authorization", "Bearer " + who.token()));
    }

    private Account friendOf(Account client) throws Exception {
        var friend = register("CLIENT");
        String id = JsonPath.read(body(send(client, "/api/v1/friends", """
                {"email": "%s"}""".formatted(friend.email()))), "$.id");
        mvc.perform(put("/api/v1/friends/" + id).header("Authorization", "Bearer " + friend.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"answer": "ACCEPT"}""")).andExpect(status().isOk());
        return friend;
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
