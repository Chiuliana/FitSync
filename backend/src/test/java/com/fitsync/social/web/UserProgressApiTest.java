package com.fitsync.social.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.social.domain.ProgressReader;
import com.fitsync.social.domain.ProgressReaders;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-20 and NFR-02 end to end: a client's progress (weight from Body Metrics, workouts from Training) seen by
 * themselves, a friend, their coach and a stranger, through the privacy Proxy.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UserProgressApiTest {

    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String WORKOUTS = "/api/v1/workouts";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext context;

    record Account(String id, String email, String token) {
    }

    @Test
    void theApplicationOffersNoReaderWithoutThePrivacyProxy() {
        assertThat(context.getBeanNamesForType(ProgressReader.class)).isEmpty();
        assertThat(context.getBeanNamesForType(ProgressReaders.class)).hasSize(1);
    }

    @Test
    void eachViewerSeesOnlyWhatAnaShares() throws Exception {
        var ana = register("CLIENT");
        var dan = friendOf(ana);
        var maria = coachOf(ana);
        var eve = register("CLIENT");
        completeBenchWorkout(ana);
        send(ana, "/api/v1/body-weight", """
                {"date": "%s", "kg": 64.2}""".formatted(LocalDate.now(ZoneOffset.UTC)))
                .andExpect(status().is2xxSuccessful());

        // nothing shared yet: only Ana sees her progress
        progress(ana, ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(ana.id()))
                .andExpect(jsonPath("$.weight.visible").value(true))
                .andExpect(jsonPath("$.weight.latest.kg").value(64.2))
                .andExpect(jsonPath("$.workouts.visible").value(true))
                .andExpect(jsonPath("$.workouts.recent.length()").value(1))
                .andExpect(jsonPath("$.workouts.recent[0].volumeKg").value(800.0));
        for (Account other : new Account[] {dan, maria, eve}) {
            progress(other, ana).andExpect(status().isOk())
                    .andExpect(jsonPath("$.weight.visible").value(false))
                    .andExpect(jsonPath("$.weight.latest").isEmpty())
                    .andExpect(jsonPath("$.workouts.visible").value(false))
                    .andExpect(jsonPath("$.workouts.recent.length()").value(0));
        }

        // weight for the coach only, workouts for friends (which includes the coach)
        mvc.perform(put("/api/v1/me/privacy").header("Authorization", "Bearer " + ana.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"visibility": {"WEIGHT": "COACH", "WORKOUTS": "FRIENDS"}}""")).andExpect(status().isOk());

        progress(maria, ana).andExpect(jsonPath("$.weight.visible").value(true))
                .andExpect(jsonPath("$.workouts.visible").value(true));
        progress(dan, ana).andExpect(jsonPath("$.weight.visible").value(false))
                .andExpect(jsonPath("$.workouts.visible").value(true))
                .andExpect(jsonPath("$.workouts.recent[0].workingSets").value(2));
        progress(eve, ana).andExpect(jsonPath("$.weight.visible").value(false))
                .andExpect(jsonPath("$.workouts.visible").value(false));
    }

    @Test
    void anUnknownIdLooksLikeAClientWhoSharesNothing() throws Exception {
        var eve = register("CLIENT");

        mvc.perform(get("/api/v1/users/" + UUID.randomUUID() + "/progress")
                        .header("Authorization", "Bearer " + eve.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weight.visible").value(false))
                .andExpect(jsonPath("$.workouts.visible").value(false));
    }

    @Test
    void aTokenIsNeeded() throws Exception {
        mvc.perform(get("/api/v1/users/" + UUID.randomUUID() + "/progress")).andExpect(status().isUnauthorized());
    }

    private ResultActions progress(Account viewer, Account owner) throws Exception {
        return mvc.perform(get("/api/v1/users/" + owner.id() + "/progress")
                .header("Authorization", "Bearer " + viewer.token()));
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

    private Account coachOf(Account client) throws Exception {
        var coach = register("COACH");
        String id = JsonPath.read(body(send(coach, "/api/v1/coach/clients", """
                {"email": "%s"}""".formatted(client.email()))), "$.id");
        send(client, "/api/v1/me/coaches/" + id + "/accept", null).andExpect(status().isOk());
        return coach;
    }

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
