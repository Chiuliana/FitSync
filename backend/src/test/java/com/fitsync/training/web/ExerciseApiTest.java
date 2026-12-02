package com.fitsync.training.web;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-04 over real HTTP. A user is registered and logged in through the public API, as a real client would:
 * the test does not reach into the Identity module's internals.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ExerciseApiTest {

    @Autowired
    MockMvc mvc;

    private String token;

    @BeforeEach
    void logIn() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String credentials = """
                {"email": "%s", "password": "gym-2026", "role": "CLIENT"}""".formatted(email);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(body, "$.accessToken");
    }

    private ResultActions getExercises(String query) throws Exception {
        return mvc.perform(get("/api/v1/exercises" + query).header("Authorization", "Bearer " + token));
    }

    @Test
    void listsTheWholeCatalogue() throws Exception {
        getExercises("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(24)))
                .andExpect(jsonPath("$[?(@.name == 'Barbell Back Squat')].weightStepKg").value(2.5))
                .andExpect(jsonPath("$[?(@.name == 'Barbell Back Squat')].type").value("COMPOUND"));
    }

    @Test
    void filtersByMuscleGroup() throws Exception {
        getExercises("?muscleGroup=chest")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].muscleGroup", everyItem(is("CHEST"))));
    }

    @Test
    void explainsAnUnknownMuscleGroup() throws Exception {
        getExercises("?muscleGroup=arms")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("training.muscle-group.unknown"));
    }

    @Test
    void theCatalogueNeedsAToken() throws Exception {
        mvc.perform(get("/api/v1/exercises")).andExpect(status().isUnauthorized());
    }
}
