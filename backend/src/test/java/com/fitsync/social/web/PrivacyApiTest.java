package com.fitsync.social.web;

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

/** FR-20 end to end: a client reads and changes their own privacy settings over HTTP. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PrivacyApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void aNewClientIsPrivateAndChoosesWhatToShare() throws Exception {
        var ana = register("CLIENT");

        privacy(ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility.WEIGHT").value("PRIVATE"))
                .andExpect(jsonPath("$.visibility.PHOTOS").value("PRIVATE"))
                .andExpect(jsonPath("$.visibility.WORKOUTS").value("PRIVATE"))
                .andExpect(jsonPath("$.visibility.NUTRITION").value("PRIVATE"));

        change(ana, """
                {"visibility": {"WEIGHT": "FRIENDS", "WORKOUTS": "PUBLIC"}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility.WEIGHT").value("FRIENDS"))
                .andExpect(jsonPath("$.visibility.WORKOUTS").value("PUBLIC"))
                .andExpect(jsonPath("$.visibility.NUTRITION").value("PRIVATE"));

        privacy(ana).andExpect(jsonPath("$.visibility.WEIGHT").value("FRIENDS"));
    }

    @Test
    void eachClientChangesOnlyTheirOwnSettings() throws Exception {
        var ana = register("CLIENT");
        var dan = register("CLIENT");

        change(ana, """
                {"visibility": {"WEIGHT": "PUBLIC"}}""").andExpect(status().isOk());

        privacy(dan).andExpect(jsonPath("$.visibility.WEIGHT").value("PRIVATE"));
    }

    @Test
    void unknownNamesAreRefusedWithStableCodesAndChangeNothing() throws Exception {
        var ana = register("CLIENT");

        change(ana, """
                {"visibility": {"STEPS": "PUBLIC"}}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.privacy.data-type-unknown"));
        change(ana, """
                {"visibility": {"WEIGHT": "PUBLIC", "WORKOUTS": "EVERYONE"}}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("social.privacy.visibility-unknown"));

        privacy(ana).andExpect(jsonPath("$.visibility.WEIGHT").value("PRIVATE"));
    }

    @Test
    void privacySettingsAreForClientsOnly() throws Exception {
        var coach = register("COACH");

        privacy(coach).andExpect(status().isForbidden());
        change(coach, """
                {"visibility": {"WEIGHT": "PUBLIC"}}""").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/me/privacy")).andExpect(status().isUnauthorized());
    }

    private ResultActions privacy(String token) throws Exception {
        return mvc.perform(get("/api/v1/me/privacy").header("Authorization", "Bearer " + token));
    }

    private ResultActions change(String token, String body) throws Exception {
        return mvc.perform(put("/api/v1/me/privacy").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Registers a user and returns their access token. */
    private String register(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
