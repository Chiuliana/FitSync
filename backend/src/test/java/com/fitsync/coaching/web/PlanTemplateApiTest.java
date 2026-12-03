package com.fitsync.coaching.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** FR-16 end to end: a coach creates a plan template over HTTP and reads it back. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PlanTemplateApiTest {

    private static final String TEMPLATES = "/api/v1/coach/templates";
    private static final String SQUAT = "e0000000-0000-0000-0000-000000000001";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";
    private static final String TWO_WEEKS = """
            {"name": "Beginner full body", "weeks": [
              {"days": [
                {"name": "Full body A", "exercises": [
                  {"exerciseId": "%s", "sets": 3, "minReps": 5},
                  {"exerciseId": "%s", "sets": 3, "minReps": 8, "maxReps": 12}]}]},
              {"days": [
                {"name": "Full body A", "exercises": [{"exerciseId": "%s", "sets": 4, "minReps": 5}]}]}]}"""
            .formatted(SQUAT, BENCH, SQUAT);

    @Autowired
    MockMvc mvc;

    @Test
    void aCoachCreatesATemplateAndReadsItBack() throws Exception {
        String maria = logIn("COACH");

        var created = create(maria, TWO_WEEKS)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", Matchers.startsWith(TEMPLATES + "/")))
                .andExpect(jsonPath("$.name").value("Beginner full body"))
                .andExpect(jsonPath("$.weeks.length()").value(2))
                .andExpect(jsonPath("$.weeks[0].number").value(1))
                .andExpect(jsonPath("$.weeks[0].days[0].name").value("Full body A"))
                .andExpect(jsonPath("$.weeks[0].days[0].exercises[0].exerciseId").value(SQUAT))
                .andExpect(jsonPath("$.weeks[0].days[0].exercises[0].maxReps").value(5))
                .andExpect(jsonPath("$.weeks[0].days[0].exercises[1].maxReps").value(12))
                .andExpect(jsonPath("$.weeks[1].days[0].exercises[0].sets").value(4))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");

        mvc.perform(get(TEMPLATES + "/" + id).header("Authorization", "Bearer " + maria))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks[0].days[0].exercises[1].id")
                        .value((String) JsonPath.read(created, "$.weeks[0].days[0].exercises[1].id")));
        mvc.perform(get(TEMPLATES).header("Authorization", "Bearer " + maria))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].weeks").value(2));
    }

    @Test
    void anotherCoachsTemplateIsNotFound() throws Exception {
        String id = JsonPath.read(create(logIn("COACH"), TWO_WEEKS).andReturn().getResponse().getContentAsString(),
                "$.id");
        String other = logIn("COACH");

        mvc.perform(get(TEMPLATES + "/" + id).header("Authorization", "Bearer " + other))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.template.not-found"));
        mvc.perform(get(TEMPLATES).header("Authorization", "Bearer " + other))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void explainsAnInvalidTemplateWithStableCodes() throws Exception {
        String maria = logIn("COACH");

        create(maria, """
                {"name": "Plan", "weeks": [{"days": [{"name": "A", "exercises": [
                  {"exerciseId": "%s", "sets": 3, "minReps": 5}]}]}]}""".formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.template.exercise-unknown"));
        create(maria, """
                {"name": "Plan", "weeks": [{"days": [{"name": "A", "exercises": []}]}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.template.exercises-invalid"));
        create(maria, """
                {"name": "Plan", "weeks": []}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.template.weeks-invalid"));
        // missing or empty parts are refused, never skipped
        String[][] gaps = {
                {"{\"name\": \"Plan\"}", "coaching.template.weeks-invalid"},
                {"{\"name\": \"Plan\", \"weeks\": [null]}", "coaching.template.days-invalid"},
                {"{\"name\": \"Plan\", \"weeks\": [{}]}", "coaching.template.days-invalid"},
                {"{\"name\": \"Plan\", \"weeks\": [{\"days\": [null]}]}", "coaching.template.days-invalid"},
                {"{\"name\": \"Plan\", \"weeks\": [{\"days\": [{\"name\": \"A\"}]}]}",
                        "coaching.template.exercises-invalid"},
                {"{\"name\": \"Plan\", \"weeks\": [{\"days\": [{\"name\": \"A\", \"exercises\": [null]}]}]}",
                        "coaching.template.exercise-unknown"}};
        for (var gap : gaps) {
            create(maria, gap[0]).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(gap[1]));
        }
    }

    @Test
    void templatesAreForCoachesOnly() throws Exception {
        create(logIn("CLIENT"), TWO_WEEKS).andExpect(status().isForbidden());
        mvc.perform(get(TEMPLATES)).andExpect(status().isUnauthorized());
    }

    private ResultActions create(String token, String json) throws Exception {
        return mvc.perform(post(TEMPLATES).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String logIn(String role) throws Exception {
        String credentials = """
                {"email": "user-%s@example.com", "password": "gym-2026", "role": "%s"}"""
                .formatted(UUID.randomUUID(), role);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials));
        return JsonPath.read(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
