package com.fitsync.social.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

/** FR-19 end to end: friend requests over HTTP, with Identity's accounts behind {@code identity.contracts}. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FriendApiTest {

    @Autowired
    MockMvc mvc;

    record Account(String id, String email, String token) {
    }

    @Test
    void anaAsksDanWhoAcceptsAndBothSeeTheFriendship() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");

        String id = JsonPath.read(body(sendRequest(ana, dan.email())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.friendEmail").value(dan.email()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.direction").value("SENT"))), "$.id");
        friends(dan).andExpect(jsonPath("$[0].direction").value("RECEIVED"))
                .andExpect(jsonPath("$[0].friendEmail").value(ana.email()));

        answer(dan, id, "ACCEPT").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        friends(ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].friendId").value(dan.id()))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }

    @Test
    void theRulesAreCheckedWithStableCodes() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        var coach = register("COACH");

        sendRequest(ana, "nobody-" + UUID.randomUUID() + "@example.com").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.user.not-found"));
        sendRequest(ana, coach.email()).andExpect(status().isBadRequest())           // coaches are not friends
                .andExpect(jsonPath("$.code").value("social.user.not-found"));
        sendRequest(ana, ana.email()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.friendship.self"));
        String id = JsonPath.read(body(sendRequest(ana, dan.email())), "$.id");
        sendRequest(dan, ana.email()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("social.friendship.exists"));

        answer(ana, id, "ACCEPT").andExpect(status().isNotFound())                    // only Dan answers
                .andExpect(jsonPath("$.code").value("social.friendship.not-found"));
        answer(dan, UUID.randomUUID().toString(), "ACCEPT").andExpect(status().isNotFound());
        answer(dan, id, "MAYBE").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.friendship.answer-unknown"));
        answer(dan, id, "REJECT").andExpect(status().isOk());
        answer(dan, id, "ACCEPT").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("social.friendship.answered"));
        friends(ana).andExpect(jsonPath("$.length()").value(0));                      // a "no" is not listed
    }

    @Test
    void friendsAreForClientsOnly() throws Exception {
        var coach = register("COACH");

        friends(coach).andExpect(status().isForbidden());
        sendRequest(coach, "someone@example.com").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/friends")).andExpect(status().isUnauthorized());
    }

    @Test
    void blockingEndsTheFriendshipStopsRequestsBothWaysAndHidesTheProgress() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        String id = JsonPath.read(body(sendRequest(ana, dan.email())), "$.id");
        answer(dan, id, "ACCEPT").andExpect(status().isOk());
        mvc.perform(put("/api/v1/me/privacy").header("Authorization", "Bearer " + ana.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"visibility": {"WORKOUTS": "FRIENDS"}}""")).andExpect(status().isOk());
        progressOf(ana, dan).andExpect(jsonPath("$.workouts.visible").value(true));

        mvc.perform(put("/api/v1/blocks/" + dan.id()).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNoContent());

        friends(ana).andExpect(jsonPath("$.length()").value(0));
        friends(dan).andExpect(jsonPath("$.length()").value(0));
        progressOf(ana, dan).andExpect(jsonPath("$.workouts.visible").value(false));   // a stranger again
        sendRequest(dan, ana.email()).andExpect(status().isBadRequest())       // as for an unknown email
                .andExpect(jsonPath("$.code").value("social.user.not-found"));
        sendRequest(ana, dan.email()).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/blocks").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$[0].userId").value(dan.id()))
                .andExpect(jsonPath("$[0].email").value(dan.email()));

        mvc.perform(delete("/api/v1/blocks/" + dan.id()).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/blocks/" + dan.id()).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("social.block.not-found"));
        sendRequest(dan, ana.email()).andExpect(status().isCreated());                   // free to ask again
        mvc.perform(put("/api/v1/blocks/" + ana.id()).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("social.block.self"));
    }

    @Test
    void blockingWithdrawsThePlacesInEachOthersOpenChallenges() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        answer(dan, JsonPath.read(body(sendRequest(ana, dan.email())), "$.id"), "ACCEPT").andExpect(status().isOk());
        String byAna = challengeWith(ana, dan);
        String byDan = challengeWith(dan, ana);
        join(ana, byDan).andExpect(status().isOk());

        mvc.perform(put("/api/v1/blocks/" + dan.id()).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNoContent());

        join(dan, byAna).andExpect(status().isNotFound());
        challenges(dan).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(byDan))
                .andExpect(jsonPath("$[0].participants.length()").value(1));        // only Dan is left in his
        challenges(ana).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(byAna))
                .andExpect(jsonPath("$[0].participants.length()").value(1));
    }

    private String challengeWith(Account creator, Account friend) throws Exception {
        String id = JsonPath.read(body(mvc.perform(post("/api/v1/challenges")
                .header("Authorization", "Bearer " + creator.token()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"workouts": 3, "days": 7, "startDate": "%s"}"""
                        .formatted(LocalDate.now(ZoneOffset.UTC).plusDays(2))))), "$.id");
        mvc.perform(post("/api/v1/challenges/" + id + "/invitations")
                .header("Authorization", "Bearer " + creator.token()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"friendId": "%s"}""".formatted(friend.id()))).andExpect(status().isOk());
        return id;
    }

    private ResultActions join(Account who, String challenge) throws Exception {
        return mvc.perform(post("/api/v1/challenges/" + challenge + "/join")
                .header("Authorization", "Bearer " + who.token()));
    }

    private ResultActions challenges(Account who) throws Exception {
        return mvc.perform(get("/api/v1/challenges").header("Authorization", "Bearer " + who.token()));
    }

    private ResultActions progressOf(Account owner, Account viewer) throws Exception {
        return mvc.perform(get("/api/v1/users/" + owner.id() + "/progress")
                .header("Authorization", "Bearer " + viewer.token()));
    }

    private ResultActions sendRequest(Account from, String email) throws Exception {
        return mvc.perform(post("/api/v1/friends").header("Authorization", "Bearer " + from.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s"}""".formatted(email)));
    }

    private ResultActions answer(Account who, String id, String answer) throws Exception {
        return mvc.perform(put("/api/v1/friends/" + id).header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"answer": "%s"}""".formatted(answer)));
    }

    private ResultActions friends(Account who) throws Exception {
        return mvc.perform(get("/api/v1/friends").header("Authorization", "Bearer " + who.token()));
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

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
