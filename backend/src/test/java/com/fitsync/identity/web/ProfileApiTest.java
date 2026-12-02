package com.fitsync.identity.web;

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
 * FR-03 and NFR-02 over real HTTP: each user reads and changes only their own profile, chosen by the token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProfileApiTest {

    private static final String PROFILE = "/api/v1/me/profile";

    @Autowired
    MockMvc mvc;

    /** A user that is registered and logged in. */
    private record LoggedInUser(String userId, String token) {
    }

    private LoggedInUser newUser() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String registered = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "gym-2026", "role": "CLIENT"}""".formatted(email)))
                .andReturn().getResponse().getContentAsString();
        String loggedIn = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "gym-2026"}""".formatted(email)))
                .andReturn().getResponse().getContentAsString();
        return new LoggedInUser(JsonPath.read(registered, "$.userId"), JsonPath.read(loggedIn, "$.accessToken"));
    }

    private ResultActions putProfile(LoggedInUser user, String goal, int heightCm) throws Exception {
        return mvc.perform(put(PROFILE).header("Authorization", "Bearer " + user.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"birthDate": "2000-06-15", "sex": "FEMALE", "heightCm": %d,
                         "activityLevel": "MODERATE", "goal": "%s"}""".formatted(heightCm, goal)));
    }

    private ResultActions getProfile(LoggedInUser user) throws Exception {
        return mvc.perform(get(PROFILE).header("Authorization", "Bearer " + user.token()));
    }

    @Test
    void aNewUserHasNoProfileYet() throws Exception {
        getProfile(newUser())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("identity.profile.not-found"));
    }

    @Test
    void fillsInTheProfileAndReadsItBackWithTheAge() throws Exception {
        var ana = newUser();

        putProfile(ana, "CUT", 168)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(ana.userId()))
                .andExpect(jsonPath("$.goal").value("CUT"));

        getProfile(ana)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.birthDate").value("2000-06-15"))
                .andExpect(jsonPath("$.age").isNumber())
                .andExpect(jsonPath("$.sex").value("FEMALE"))
                .andExpect(jsonPath("$.heightCm").value(168))
                .andExpect(jsonPath("$.activityLevel").value("MODERATE"))
                .andExpect(jsonPath("$.goal").value("CUT"));
    }

    @Test
    void changingTheGoalReplacesTheProfile() throws Exception {
        var ana = newUser();
        putProfile(ana, "CUT", 168);

        putProfile(ana, "BULK", 168).andExpect(status().isOk());

        getProfile(ana).andExpect(jsonPath("$.goal").value("BULK"));
    }

    @Test
    void eachUserSeesOnlyTheirOwnProfile() throws Exception {
        var ana = newUser();
        var bob = newUser();
        putProfile(ana, "CUT", 168);
        putProfile(bob, "BULK", 185);

        getProfile(ana).andExpect(jsonPath("$.userId").value(ana.userId())).andExpect(jsonPath("$.goal").value("CUT"));
        getProfile(bob).andExpect(jsonPath("$.userId").value(bob.userId())).andExpect(jsonPath("$.goal").value("BULK"));
    }

    @Test
    void explainsAnInvalidFieldWithAStableCode() throws Exception {
        putProfile(newUser(), "CUT", 1750)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.profile.height.out-of-range"));
    }

    @Test
    void theProfileNeedsAToken() throws Exception {
        mvc.perform(get(PROFILE)).andExpect(status().isUnauthorized());
        mvc.perform(put(PROFILE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
