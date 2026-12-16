package com.fitsync.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** FR-30, NFR-03 end to end: a client downloads their data, then deletes the account and everything in every module. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MyDataApiTest {

    record Account(String id, String email, String token) {
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void aClientExportsTheirDataAndThenDeletesTheAccountEverywhere() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        var today = LocalDate.now().toString();
        send(ana, post("/api/v1/body-weight"), """
                {"date": "%s", "kg": 64.2}""".formatted(today)).andExpect(status().is2xxSuccessful());
        send(ana, post("/api/v1/water"), """
                {"date": "%s", "ml": 500}""".formatted(today)).andExpect(status().is2xxSuccessful());
        send(ana, put("/api/v1/me/privacy"), """
                {"visibility": {"WEIGHT": "FRIENDS"}}""").andExpect(status().isOk());
        String friendship = JsonPath.read(body(send(dan, post("/api/v1/friends"), """
                {"email": "%s"}""".formatted(ana.email())).andExpect(status().isCreated())), "$.id");
        send(ana, put("/api/v1/friends/" + friendship), """
                {"answer": "ACCEPT"}""").andExpect(status().isOk());

        mvc.perform(get("/api/v1/me/data").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"fitsync-my-data.json\""))
                .andExpect(jsonPath("$.userId").value(ana.id()))
                .andExpect(jsonPath("$.identity.account[0].email").value(ana.email()))
                .andExpect(jsonPath("$.identity.account[0].password_hash").doesNotExist())
                .andExpect(jsonPath("$.metrics.weighIns[0].kg").value(64.2))
                .andExpect(jsonPath("$.nutrition.water.length()").value(1))
                .andExpect(jsonPath("$.social.friendships.length()").value(1))
                .andExpect(jsonPath("$.social.privacy[0].data_type").value("WEIGHT"))
                .andExpect(jsonPath("$.training.workouts.length()").value(0));

        send(ana, post("/api/v1/me/delete"), """
                {"password": "wrong-password"}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.password.wrong"));
        assertThat(count("metrics.body_weight", "owner_id", ana.id())).isEqualTo(1);    // nothing went

        send(ana, post("/api/v1/me/delete"), """
                {"password": "gym-2026"}""").andExpect(status().isNoContent());

        assertThat(count("identity.user_account", "id", ana.id())).isZero();
        mvc.perform(get("/api/v1/friends").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isUnauthorized());                                  // her token went with her
        assertThat(count("metrics.body_weight", "owner_id", ana.id())).isZero();
        assertThat(count("nutrition.water_entry", "owner_id", ana.id())).isZero();
        assertThat(count("social.privacy_setting", "user_id", ana.id())).isZero();
        assertThat(count("social.friendship", "addressee_id", ana.id())).isZero();
        mvc.perform(get("/api/v1/friends").header("Authorization", "Bearer " + dan.token()))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "gym-2026"}""".formatted(ana.email()))).andExpect(status().isUnauthorized());
    }

    @Test
    void aCoachIsDeletedAndTheirClientKeepsTheirOwnData() throws Exception {
        var coach = register("COACH");
        var client = register("CLIENT");
        send(coach, post("/api/v1/coach/clients"), """
                {"email": "%s"}""".formatted(client.email())).andExpect(status().isCreated());
        send(client, post("/api/v1/body-weight"), """
                {"date": "%s", "kg": 80}""".formatted(LocalDate.now())).andExpect(status().is2xxSuccessful());

        send(coach, post("/api/v1/me/delete"), """
                {"password": "gym-2026"}""").andExpect(status().isNoContent());

        assertThat(count("coaching.coach_client", "client_id", client.id())).isZero();
        assertThat(count("metrics.body_weight", "owner_id", client.id())).isEqualTo(1);
        mvc.perform(get("/api/v1/me/data")).andExpect(status().isUnauthorized());
    }

    @Test
    void aDeletedUsersEmailDisappearsFromOtherPeoplesNotifications() throws Exception {
        var ana = register("CLIENT");
        var dan = friendOf(ana);
        String challenge = JsonPath.read(body(send(ana, post("/api/v1/challenges"), """
                {"workouts": 3, "days": 7, "startDate": "%s"}""".formatted(LocalDate.now().plusDays(3)))), "$.id");
        send(ana, post("/api/v1/challenges/" + challenge + "/invitations"), """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());
        assertThat(count("notification.notification", "recipient_id", dan.id())).isEqualTo(1);

        send(ana, post("/api/v1/me/delete"), """
                {"password": "gym-2026"}""").andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM notification.notification WHERE title || body LIKE ?",
                Integer.class, "%" + ana.email() + "%")).isZero();
    }

    @Test
    void aDeletedParticipantLeavesTheChallengeWorkingForTheOthers() throws Exception {
        var ana = register("CLIENT");
        var dan = friendOf(ana);
        var eve = friendOf(ana);
        var ion = friendOf(ana);
        String challenge = JsonPath.read(body(send(ana, post("/api/v1/challenges"), """
                {"workouts": 3, "days": 7, "startDate": "%s"}""".formatted(LocalDate.now().plusDays(3)))
                .andExpect(status().isCreated())), "$.id");
        for (var friend : List.of(dan, eve, ion)) {
            send(ana, post("/api/v1/challenges/" + challenge + "/invitations"), """
                    {"friendId": "%s"}""".formatted(friend.id())).andExpect(status().isOk());
        }

        send(dan, post("/api/v1/me/delete"), """
                {"password": "gym-2026"}""").andExpect(status().isNoContent());

        assertThat(count("social.challenge_participant", "user_id", dan.id())).isZero();
        assertThat(jdbc.queryForList("""
                SELECT user_id FROM social.challenge_participant WHERE challenge_id = ? ORDER BY position""",
                String.class, UUID.fromString(challenge))).containsExactly(ana.id(), eve.id(), ion.id());
        for (var left : List.of(ana, eve, ion)) {
            mvc.perform(get("/api/v1/challenges").header("Authorization", "Bearer " + left.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].participants.length()").value(3));
        }
    }

    private Account friendOf(Account client) throws Exception {
        var friend = register("CLIENT");
        String id = JsonPath.read(body(send(client, post("/api/v1/friends"), """
                {"email": "%s"}""".formatted(friend.email())).andExpect(status().isCreated())), "$.id");
        send(friend, put("/api/v1/friends/" + id), """
                {"answer": "ACCEPT"}""").andExpect(status().isOk());
        return friend;
    }

    private int count(String table, String column, String id) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE " + column + " = ?", Integer.class,
                UUID.fromString(id));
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

    private ResultActions send(Account who, MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
