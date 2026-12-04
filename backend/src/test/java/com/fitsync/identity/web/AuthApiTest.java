package com.fitsync.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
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

/**
 * FR-01, FR-02, NFR-01 over real HTTP requests: the whole chain from JSON to PostgreSQL and back,
 * including Spring Security. Each test uses its own email, because the database is shared between tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private ResultActions register(String email, String password, String role) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "%s", "role": "%s"}""".formatted(email, password, role)));
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "%s"}""".formatted(email, password)));
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = logIn(email, password).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    // ---- registration ----

    @Test
    void registersAClient() throws Exception {
        String email = uniqueEmail();

        register(email, "gym-2026", "CLIENT")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").isNotEmpty())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CLIENT"));
    }

    @Test
    void storesOnlyABcryptHashOfThePassword() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "COACH");

        String stored = jdbc.queryForObject(
                "SELECT password_hash FROM identity.user_account WHERE email = ?", String.class, email);

        assertThat(stored).startsWith("$2").doesNotContain("gym-2026");
    }

    @Test
    void refusesASecondAccountWithTheSameEmail() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");

        register(email.toUpperCase(), "other-pass", "COACH")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("identity.email.taken"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void explainsInvalidInputWithAStableCode() throws Exception {
        register("not-an-email", "gym-2026", "CLIENT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.email.invalid"));
        register(uniqueEmail(), "short", "CLIENT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.password.too-short"));
    }

    @Test
    void nobodyCanRegisterAsAdministrator() throws Exception {
        register(uniqueEmail(), "gym-2026", "ADMIN")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("identity.role.not-self-registrable"));
    }

    // ---- login ----

    @Test
    void logsInWithTheRightPasswordAndReceivesAFifteenMinuteBearerToken() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");

        String body = logIn(email, "gym-2026")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        Instant expiresAt = Instant.parse(JsonPath.read(body, "$.expiresAt"));
        assertThat(expiresAt).isBetween(Instant.now().plus(Duration.ofMinutes(14)), Instant.now().plus(Duration.ofMinutes(16)));
    }

    @Test
    void refusesAWrongPasswordAndAnUnknownEmailWithTheSameAnswer() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");

        logIn(email, "wrong-pass")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identity.credentials.invalid"));
        logIn(uniqueEmail(), "gym-2026")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identity.credentials.invalid"));
    }

    // ---- protected endpoints (NFR-01) ----

    @Test
    void everyOtherEndpointNeedsAToken() throws Exception {
        mvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenOpensProtectedEndpoints() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");
        String token = tokenFor(email, "gym-2026");

        mvc.perform(get("/actuator/info").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void aTamperedTokenIsRefused() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");
        String token = tokenFor(email, "gym-2026");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        mvc.perform(get("/actuator/info").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theHealthCheckStaysOpenForDocker() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
    // ---- session refresh and sign-out (FR-01, NFR-01; Phase 2) ----

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("""
                {"refreshToken": "%s"}""".formatted(refreshToken)));
    }

    private static String read(ResultActions response, String path) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), path);
    }

    @Test
    void theSignInAlsoGivesARefreshTokenThatRenewsTheSession() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");
        String firstRefresh = read(logIn(email, "gym-2026")
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshExpiresAt").isNotEmpty()), "$.refreshToken");

        var renewed = refresh(firstRefresh)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
        String access = read(renewed, "$.accessToken");
        String nextRefresh = read(renewed, "$.refreshToken");

        assertThat(nextRefresh).isNotEqualTo(firstRefresh);
        mvc.perform(get("/actuator/info").header("Authorization", "Bearer " + access)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("""
                select count(*) from identity.refresh_token t join identity.user_account u on u.id = t.user_id
                where u.email = ?""", Integer.class, email)).isEqualTo(2);
    }

    @Test
    void aReusedRefreshTokenEndsTheSessionEverywhere() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");
        String stolen = read(logIn(email, "gym-2026"), "$.refreshToken");
        String users = read(refresh(stolen), "$.refreshToken");          // the user refreshed first

        refresh(stolen)                                                  // the copy comes back
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identity.refresh-token.invalid"));
        refresh(users).andExpect(status().isUnauthorized());             // the user must sign in again too
    }

    @Test
    void signingOutEndsTheRefreshTokenAndUnknownTokensGetTheSameAnswer() throws Exception {
        String email = uniqueEmail();
        register(email, "gym-2026", "CLIENT");
        String refreshToken = read(logIn(email, "gym-2026"), "$.refreshToken");

        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON).content("""
                {"refreshToken": "%s"}""".formatted(refreshToken))).andExpect(status().isNoContent());

        refresh(refreshToken)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identity.refresh-token.invalid"));
        refresh("made-up")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("identity.refresh-token.invalid"));
    }
}
