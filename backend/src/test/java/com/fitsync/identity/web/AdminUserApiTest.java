package com.fitsync.identity.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHasher;
import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Instant;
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

/** FR-29 end to end: the administrator lists accounts, changes a role, and suspends an account. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminUserApiTest {

    private static final String PASSWORD = "gym-2026";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordHasher hasher;

    record Account(String id, String email) {
    }

    @Test
    void theAdministratorChangesARoleAndSuspendsAnAccountWhichCanNoLongerSignIn() throws Exception {
        var admin = admin();
        String adminToken = token(admin.email());
        var dan = register("CLIENT");
        String danRefresh = JsonPath.read(body(logIn(dan.email())), "$.refreshToken");

        mvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == '%s')].role".formatted(dan.email())).value("CLIENT"))
                .andExpect(jsonPath("$[?(@.email == '%s')].status".formatted(dan.email())).value("ACTIVE"));

        change(adminToken, dan.id(), """
                {"role": "COACH"}""").andExpect(status().isOk()).andExpect(jsonPath("$.role").value("COACH"));
        change(adminToken, dan.id(), """
                {"status": "SUSPENDED"}""").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUSPENDED"));

        logIn(dan.email()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("identity.account.suspended"));
        logIn(dan.email(), "wrong-password").andExpect(status().isUnauthorized());     // no hint without the password
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("""
                {"refreshToken": "%s"}""".formatted(danRefresh))).andExpect(status().isUnauthorized());

        change(adminToken, dan.id(), """
                {"status": "ACTIVE"}""").andExpect(status().isOk());
        logIn(dan.email()).andExpect(status().isOk());
    }

    @Test
    void aTokenStopsWorkingAtOnceWhenTheAccountIsSuspendedOrItsRoleChanges() throws Exception {
        String adminToken = token(admin().email());
        var dan = register("CLIENT");
        String asClient = token(dan.email());
        friends(asClient).andExpect(status().isOk());

        change(adminToken, dan.id(), """
                {"status": "SUSPENDED"}""").andExpect(status().isOk());
        friends(asClient).andExpect(status().isUnauthorized());
        change(adminToken, dan.id(), """
                {"status": "ACTIVE"}""").andExpect(status().isOk());
        friends(asClient).andExpect(status().isOk());

        change(adminToken, dan.id(), """
                {"role": "COACH"}""").andExpect(status().isOk());
        friends(asClient).andExpect(status().isUnauthorized());                       // it still says CLIENT
        mvc.perform(get("/api/v1/coach/clients").header("Authorization", "Bearer " + token(dan.email())))
                .andExpect(status().isOk());                                          // a new one says COACH
    }

    @Test
    void aCoachWhoBecomesAClientNoLongerCoachesAnybody() throws Exception {
        String adminToken = token(admin().email());
        var maria = register("COACH");
        var ana = register("CLIENT");
        var dan = register("CLIENT");
        String anaToken = token(ana.email());
        String danToken = token(dan.email());
        String anasLink = invite(maria, ana);
        answer(anaToken, anasLink).andExpect(status().isOk());
        String dansInvitation = invite(maria, dan);
        mvc.perform(put("/api/v1/me/privacy").header("Authorization", "Bearer " + anaToken)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"visibility": {"WORKOUTS": "COACH"}}""")).andExpect(status().isOk());
        progress(ana, token(maria.email())).andExpect(jsonPath("$.workouts.visible").value(true));

        change(adminToken, maria.id(), """
                {"role": "CLIENT"}""").andExpect(status().isOk());

        progress(ana, token(maria.email())).andExpect(status().isOk())
                .andExpect(jsonPath("$.workouts.visible").value(false));
        answer(danToken, dansInvitation).andExpect(status().isConflict());            // nobody is left to accept
        answer(anaToken, invite(register("COACH"), ana)).andExpect(status().isOk());  // Ana is free to choose again
    }

    private String invite(Account coach, Account client) throws Exception {
        return JsonPath.read(body(mvc.perform(post("/api/v1/coach/clients")
                .header("Authorization", "Bearer " + token(coach.email())).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s"}""".formatted(client.email())))), "$.id");
    }

    private ResultActions answer(String clientToken, String invitation) throws Exception {
        return mvc.perform(post("/api/v1/me/coaches/" + invitation + "/accept")
                .header("Authorization", "Bearer " + clientToken));
    }

    private ResultActions progress(Account owner, String viewerToken) throws Exception {
        return mvc.perform(get("/api/v1/users/" + owner.id() + "/progress")
                .header("Authorization", "Bearer " + viewerToken));
    }

    @Test
    void refusesSelfChangesUnknownValuesUnknownUsersAndNonAdministrators() throws Exception {
        var admin = admin();
        String adminToken = token(admin.email());
        var dan = register("CLIENT");

        change(adminToken, admin.id(), """
                {"status": "SUSPENDED"}""").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("identity.admin.self"));
        change(adminToken, dan.id(), """
                {"role": "OWNER"}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.admin.change-invalid"));
        change(adminToken, UUID.randomUUID().toString(), """
                {"role": "COACH"}""").andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + token(dan.email())))
                .andExpect(status().isForbidden());
    }

    private ResultActions friends(String token) throws Exception {
        return mvc.perform(get("/api/v1/friends").header("Authorization", "Bearer " + token));
    }

    private Account admin() {
        var id = UUID.randomUUID();
        var email = "admin-" + id + "@example.com";
        jdbc.update("INSERT INTO identity.user_account (id, email, password_hash, role, registered_at) VALUES (?, ?, ?, 'ADMIN', ?)",
                id, email, hasher.hash(new Password(PASSWORD)).value(), Timestamp.from(Instant.now()));
        return new Account(id.toString(), email);
    }

    private Account register(String role) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String id = JsonPath.read(body(mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s", "role": "%s"}""".formatted(email, PASSWORD, role)))), "$.userId");
        return new Account(id, email);
    }

    private ResultActions change(String token, String userId, String json) throws Exception {
        return mvc.perform(patch("/api/v1/admin/users/" + userId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions logIn(String email) throws Exception {
        return logIn(email, PASSWORD);
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "%s"}""".formatted(email, password)));
    }

    private String token(String email) throws Exception {
        return JsonPath.read(body(logIn(email)), "$.accessToken");
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
