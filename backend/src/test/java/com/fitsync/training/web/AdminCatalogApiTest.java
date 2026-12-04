package com.fitsync.training.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

/** FR-29 end to end: the administrator adds and corrects exercises and foods; everyone else may only read them. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminCatalogApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordHasher hasher;

    @Test
    void theAdministratorAddsAndCorrectsAnExercise() throws Exception {
        String admin = adminToken();
        String name = "Landmine Press " + UUID.randomUUID().toString().substring(0, 6);
        String id = JsonPath.read(body(send(admin, post("/api/v1/admin/exercises"), """
                {"name": "%s", "muscleGroup": "SHOULDERS", "equipment": "BARBELL", "type": "COMPOUND",
                 "weightStepKg": 2.5}""".formatted(name)).andExpect(status().isCreated())), "$.id");

        send(admin, put("/api/v1/admin/exercises/" + id), """
                {"name": "%s", "muscleGroup": "SHOULDERS", "equipment": "BARBELL", "type": "COMPOUND",
                 "weightStepKg": 1.25}""".formatted(name)).andExpect(status().isOk())
                .andExpect(jsonPath("$.weightStepKg").value(1.25));
        mvc.perform(get("/api/v1/exercises").header("Authorization", "Bearer " + client()))
                .andExpect(jsonPath("$[?(@.id == '%s')].weightStepKg".formatted(id)).value(1.25));

        send(admin, post("/api/v1/admin/exercises"), """
                {"name": "%s", "muscleGroup": "SHOULDERS", "equipment": "BARBELL", "type": "COMPOUND",
                 "weightStepKg": 2.5}""".formatted(name.toUpperCase())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("training.exercise.name-taken"));
        send(admin, post("/api/v1/admin/exercises"), """
                {"name": "X", "muscleGroup": "NECK", "equipment": "BARBELL", "type": "COMPOUND", "weightStepKg": 2.5}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("training.exercise.invalid"));
        send(admin, put("/api/v1/admin/exercises/" + UUID.randomUUID()), """
                {"name": "Y", "muscleGroup": "CORE", "equipment": "CABLE", "type": "ISOLATION", "weightStepKg": 2.5}""")
                .andExpect(status().isNotFound());
        send(client(), post("/api/v1/admin/exercises"), "{}").andExpect(status().isForbidden());
        jdbc.update("DELETE FROM training.exercise WHERE id = ?", UUID.fromString(id));  // other tests count the catalogue
    }

    @Test
    void theAdministratorAddsAndCorrectsAFood() throws Exception {
        String admin = adminToken();
        String id = JsonPath.read(body(send(admin, post("/api/v1/admin/foods"), """
                {"name": "Skyr, plain", "kcal": 63, "proteinG": 11, "carbsG": 4, "fatG": 0.2}""")
                .andExpect(status().isCreated())), "$.id");

        send(admin, put("/api/v1/admin/foods/" + id), """
                {"name": "Skyr, plain", "kcal": 64, "proteinG": 11.5, "carbsG": 4, "fatG": 0.2}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.kcal").value(64));
        send(admin, post("/api/v1/admin/foods"), """
                {"name": "Impossible", "kcal": 950, "proteinG": 0, "carbsG": 0, "fatG": 100}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("nutrition.food.invalid"));
        send(admin, put("/api/v1/admin/foods/" + UUID.randomUUID()), """
                {"name": "Nothing", "kcal": 1, "proteinG": 0, "carbsG": 0, "fatG": 0}""").andExpect(status().isNotFound());
        send(client(), post("/api/v1/admin/foods"), "{}").andExpect(status().isForbidden());
        jdbc.update("DELETE FROM nutrition.food WHERE id = ?", UUID.fromString(id));
    }

    private String adminToken() throws Exception {
        var id = UUID.randomUUID();
        var email = "admin-" + id + "@example.com";
        jdbc.update("INSERT INTO identity.user_account (id, email, password_hash, role, registered_at) VALUES (?, ?, ?, 'ADMIN', ?)",
                id, email, hasher.hash(new Password("gym-2026")).value(), Timestamp.from(Instant.now()));
        return logIn(email);
    }

    private String client() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "gym-2026", "role": "CLIENT"}""".formatted(email)));
        return logIn(email);
    }

    private String logIn(String email) throws Exception {
        return JsonPath.read(body(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "gym-2026"}""".formatted(email)))), "$.accessToken");
    }

    private ResultActions send(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String json) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
