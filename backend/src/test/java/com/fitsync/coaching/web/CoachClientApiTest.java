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

/** The coach–client link end to end, across Identity and Coaching: invite by email, then accept or decline. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CoachClientApiTest {

    private static final String COACH_CLIENTS = "/api/v1/coach/clients";
    private static final String MY_COACHES = "/api/v1/me/coaches";

    @Autowired
    MockMvc mvc;

    record Account(String email, String token) {
    }

    @Test
    void theCoachInvitesByEmailAndTheClientAccepts() throws Exception {
        var maria = register("COACH");
        var ana = register("CLIENT");

        String id = JsonPath.read(invite(maria, ana.email())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.coachEmail").value(maria.email()))
                .andExpect(jsonPath("$.clientEmail").value(ana.email()))
                .andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(get(MY_COACHES).header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].coachEmail").value(maria.email()));

        answer(ana, id, "accept").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(get(COACH_CLIENTS).header("Authorization", "Bearer " + maria.token()))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].respondedAt").isNotEmpty());
        answer(ana, id, "decline").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("coaching.link.answered"));
    }

    @Test
    void explainsWhyALinkCannotBeMade() throws Exception {
        var maria = register("COACH");
        var ioan = register("COACH");
        var ana = register("CLIENT");

        invite(maria, "nobody-" + UUID.randomUUID() + "@example.com").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.client.not-found"));
        invite(maria, ioan.email()).andExpect(status().isBadRequest())          // a coach is not a client
                .andExpect(jsonPath("$.code").value("coaching.client.not-found"));
        String fromMaria = JsonPath.read(invite(maria, ana.email()).andReturn().getResponse().getContentAsString(),
                "$.id");
        invite(maria, ana.email()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("coaching.link.exists"));
        String fromIoan = JsonPath.read(invite(ioan, ana.email()).andReturn().getResponse().getContentAsString(),
                "$.id");
        answer(ana, fromMaria, "accept");

        answer(ana, fromIoan, "accept").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("coaching.link.client-has-coach"));
        answer(ana, fromIoan, "decline").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void onlyTheInvitedClientSeesAndAnswersTheInvitation() throws Exception {
        var maria = register("COACH");
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        String id = JsonPath.read(invite(maria, ana.email()).andReturn().getResponse().getContentAsString(), "$.id");

        answer(dan, id, "accept").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.link.not-found"));
        mvc.perform(get(MY_COACHES).header("Authorization", "Bearer " + dan.token()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void theClientEndsTheCoachingAndTheCoachSeesNothingAnyMore() throws Exception {
        var maria = register("COACH");
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        var invitation = invite(maria, ana.email()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(invitation, "$.id");
        String progress = COACH_CLIENTS + "/" + JsonPath.read(invitation, "$.clientId") + "/progress";
        end(ana, id).andExpect(status().isConflict())                             // an invitation is declined, not ended
                .andExpect(jsonPath("$.code").value("coaching.link.not-active"));
        answer(ana, id, "accept");
        mvc.perform(get(progress).header("Authorization", "Bearer " + maria.token())).andExpect(status().isOk());

        end(dan, id).andExpect(status().isNotFound());
        end(ana, id).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENDED"))
                .andExpect(jsonPath("$.endedAt").isNotEmpty());

        mvc.perform(get(progress).header("Authorization", "Bearer " + maria.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.client.not-coached"));
        end(maria, id).andExpect(status().isConflict());                          // already ended
        invite(maria, ana.email()).andExpect(status().isCreated());               // and may start again
        mvc.perform(post("/api/v1/coach-links/" + id + "/end")).andExpect(status().isUnauthorized());
    }

    @Test
    void eachSideUsesOnlyItsOwnEndpoints() throws Exception {
        var ana = register("CLIENT");
        var maria = register("COACH");

        invite(ana, maria.email()).andExpect(status().isForbidden());
        mvc.perform(get(MY_COACHES).header("Authorization", "Bearer " + maria.token()))
                .andExpect(status().isForbidden());
        mvc.perform(get(COACH_CLIENTS)).andExpect(status().isUnauthorized());
    }

    private ResultActions invite(Account coach, String email) throws Exception {
        return mvc.perform(post(COACH_CLIENTS).header("Authorization", "Bearer " + coach.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s"}""".formatted(email)));
    }

    private ResultActions end(Account account, String id) throws Exception {
        return mvc.perform(post("/api/v1/coach-links/" + id + "/end")
                .header("Authorization", "Bearer " + account.token()));
    }

    private ResultActions answer(Account client, String id, String answer) throws Exception {
        return mvc.perform(post(MY_COACHES + "/" + id + "/" + answer)
                .header("Authorization", "Bearer " + client.token()));
    }

    private Account register(String role) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String credentials = """
                {"email": "%s", "password": "gym-2026", "role": "%s"}""".formatted(email, role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return new Account(email, JsonPath.read(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(credentials)).andReturn().getResponse()
                .getContentAsString(), "$.accessToken"));
    }
}
