package com.fitsync.notification.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.TestcontainersConfiguration.MailpitContainer;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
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
 * FR-24 end to end: an event in another module (Social: a challenge invitation) becomes a notification in the app and
 * a real email, caught by Mailpit; the recipient reads and marks it, and nobody else can (NFR-02).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class NotificationApiTest {

    private static final String NOTIFICATIONS = "/api/v1/notifications";

    @Autowired
    MockMvc mvc;

    @Autowired
    MailpitContainer mailpit;

    record Account(String id, String email, String token) {
    }

    @Test
    void aChallengeInvitationReachesTheAppAndTheInbox() throws Exception {
        var ana = register();
        var dan = friendOf(ana);
        String challenge = JsonPath.read(body(send(ana, "/api/v1/challenges", """
                {"workouts": 12, "days": 30, "startDate": "%s"}""".formatted(LocalDate.now(ZoneOffset.UTC).plusDays(3)))),
                "$.id");

        send(ana, "/api/v1/challenges/" + challenge + "/invitations", """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());

        mvc.perform(get(NOTIFICATIONS).header("Authorization", "Bearer " + dan.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CHALLENGE_INVITATION"))
                .andExpect(jsonPath("$[0].title").value("Challenge invitation from " + ana.email()))
                .andExpect(jsonPath("$[0].read").value(false));
        mvc.perform(get(NOTIFICATIONS).header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.length()").value(0));                        // Ana was not told anything

        assertThat(subjectsSentTo(dan.email())).containsExactly("Challenge invitation from " + ana.email());
    }

    @Test
    void anInviterWithAVeryLongEmailGetsAShortenedTitle() throws Exception {
        var ana = register("a".repeat(60) + "@" + "long-domain.".repeat(6) + UUID.randomUUID() + ".com");
        var dan = friendOf(ana);
        String challenge = JsonPath.read(body(send(ana, "/api/v1/challenges", """
                {"workouts": 12, "days": 30, "startDate": "%s"}""".formatted(LocalDate.now(ZoneOffset.UTC).plusDays(3)))),
                "$.id");

        send(ana, "/api/v1/challenges/" + challenge + "/invitations", """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());

        String title = JsonPath.read(body(mvc.perform(get(NOTIFICATIONS)
                .header("Authorization", "Bearer " + dan.token()))), "$[0].title");
        assertThat(title).startsWith("Challenge invitation from aaa").endsWith("…").hasSize(120);
    }

    @Test
    void onlyTheRecipientMarksANotificationRead() throws Exception {
        var ana = register();
        var dan = friendOf(ana);
        String challenge = JsonPath.read(body(send(ana, "/api/v1/challenges", """
                {"workouts": 5, "days": 10, "startDate": "%s"}""".formatted(LocalDate.now(ZoneOffset.UTC).plusDays(1)))),
                "$.id");
        send(ana, "/api/v1/challenges/" + challenge + "/invitations", """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());
        String id = JsonPath.read(body(mvc.perform(get(NOTIFICATIONS)
                .header("Authorization", "Bearer " + dan.token()))), "$[0].id");

        mvc.perform(put(NOTIFICATIONS + "/" + id + "/read").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("notification.not-found"));
        mvc.perform(put(NOTIFICATIONS + "/" + id + "/read").header("Authorization", "Bearer " + dan.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
        mvc.perform(get(NOTIFICATIONS).header("Authorization", "Bearer " + dan.token()))
                .andExpect(jsonPath("$[0].read").value(true));
    }

    @Test
    void preferencesAreOwnAndAnInvitationWithEmailOffStaysInTheAppOnly() throws Exception {
        var ana = register();
        var dan = friendOf(ana);
        mvc.perform(put("/api/v1/me/notification-preferences").header("Authorization", "Bearer " + dan.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferences": {"CHALLENGE_INVITATION": {"EMAIL": false}}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferences.CHALLENGE_INVITATION.EMAIL").value(false))
                .andExpect(jsonPath("$.preferences.CHALLENGE_INVITATION.IN_APP").value(true));
        mvc.perform(get("/api/v1/me/notification-preferences").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.preferences.CHALLENGE_INVITATION.EMAIL").value(true));   // Ana's are her own
        mvc.perform(put("/api/v1/me/notification-preferences").header("Authorization", "Bearer " + dan.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferences": {"NEW_PLAN": {"SMS": false}}}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("notification.preference.unknown"));

        String challenge = JsonPath.read(body(send(ana, "/api/v1/challenges", """
                {"workouts": 5, "days": 10, "startDate": "%s"}""".formatted(LocalDate.now(ZoneOffset.UTC).plusDays(1)))),
                "$.id");
        send(ana, "/api/v1/challenges/" + challenge + "/invitations", """
                {"friendId": "%s"}""".formatted(dan.id())).andExpect(status().isOk());

        mvc.perform(get(NOTIFICATIONS).header("Authorization", "Bearer " + dan.token()))
                .andExpect(jsonPath("$.length()").value(1));
        Thread.sleep(500);                                                       // give Mailpit time, then check
        assertThat(subjectsSentTo(dan.email())).isEmpty();
    }

    @Test
    void withoutATokenTheAnswerIs401() throws Exception {
        mvc.perform(get(NOTIFICATIONS)).andExpect(status().isUnauthorized());
        mvc.perform(put(NOTIFICATIONS + "/" + UUID.randomUUID() + "/read")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me/notification-preferences")).andExpect(status().isUnauthorized());
    }

    /** Asks Mailpit's API for the subjects of the emails sent to this address (waits a little for it to index). */
    private List<String> subjectsSentTo(String email) throws Exception {
        var query = URLEncoder.encode("to:\"" + email + "\"", StandardCharsets.UTF_8);
        var request = HttpRequest.newBuilder(URI.create(mailpit.apiUrl() + "/api/v1/search?query=" + query)).build();
        try (var http = HttpClient.newHttpClient()) {
            List<String> subjects = List.of();
            for (int attempt = 0; attempt < 20 && subjects.isEmpty(); attempt++) {
                var json = http.send(request, HttpResponse.BodyHandlers.ofString()).body();
                subjects = JsonPath.read(json, "$.messages[*].Subject");
                if (subjects.isEmpty()) {
                    Thread.sleep(100);
                }
            }
            return subjects;
        }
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
        return register("user-" + UUID.randomUUID() + "@example.com");
    }

    private Account register(String email) throws Exception {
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
