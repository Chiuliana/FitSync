package com.fitsync.coaching.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.coaching.domain.PlanAssigned;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-17 end to end: a coach assigns a personalised copy of a template to a client who accepted their invitation,
 * and the client reads their plan; the template and other clients' plans do not change (Prototype, pattern 2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class PlanAssignmentApiTest {

    private static final String SQUAT = "e0000000-0000-0000-0000-000000000001";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ApplicationEvents applicationEvents;

    record Account(String id, String email, String token) {
    }

    @Test
    void eachClientGetsTheirOwnCopyPersonalisedWithoutChangingTheTemplate() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        var dan = clientOf(maria);
        String template = createTemplate(maria);
        String templateId = JsonPath.read(template, "$.id");
        String squatInTemplate = JsonPath.read(template, "$.weeks[0].days[0].exercises[0].id");

        assign(maria, templateId, """
                {"clientId": "%s", "changes": [{"planExerciseId": "%s", "sets": 4, "minReps": 3}]}"""
                .formatted(ana.id(), squatInTemplate))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.templateId").value(templateId))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.plan.weeks[0].days[0].exercises[0].sets").value(4));
        assign(maria, templateId, """
                {"clientId": "%s"}""".formatted(dan.id())).andExpect(status().isCreated());

        myPlan(ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.name").value("Strength"))
                .andExpect(jsonPath("$.plan.weeks[0].days[0].exercises[0].sets").value(4))
                .andExpect(jsonPath("$.plan.weeks[0].days[0].exercises[0].maxReps").value(3));
        myPlan(dan).andExpect(jsonPath("$.plan.weeks[0].days[0].exercises[0].sets").value(3));
        mvc.perform(get("/api/v1/coach/templates/" + templateId).header("Authorization", "Bearer " + maria.token()))
                .andExpect(jsonPath("$.weeks[0].days[0].exercises[0].sets").value(3));
        mvc.perform(get("/api/v1/coach/templates").header("Authorization", "Bearer " + maria.token()))
                .andExpect(jsonPath("$.length()").value(1));                // the copies are not templates
        assertThat(applicationEvents.stream(PlanAssigned.class)).hasSize(2);
    }

    @Test
    void onlyAClientWhoAcceptedGetsAPlan() throws Exception {
        var maria = register("COACH");
        var ana = register("CLIENT");
        String templateId = JsonPath.read(createTemplate(maria), "$.id");
        myPlan(ana).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.assignment.not-found"));

        assign(maria, templateId, """
                {"clientId": "%s"}""".formatted(ana.id())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.assignment.client-not-linked"));
        invite(maria, ana);                                                  // invited, not accepted yet
        assign(maria, templateId, """
                {"clientId": "%s"}""".formatted(ana.id())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.assignment.client-not-linked"));
    }

    @Test
    void anotherCoachsTemplateIsNotFoundAndChangesAreChecked() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        String othersTemplate = JsonPath.read(createTemplate(register("COACH")), "$.id");
        String templateId = JsonPath.read(createTemplate(maria), "$.id");

        assign(maria, othersTemplate, """
                {"clientId": "%s"}""".formatted(ana.id())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("coaching.template.not-found"));
        assign(maria, templateId, """
                {"clientId": "%s", "changes": [{"planExerciseId": "%s", "sets": 3, "minReps": 5}]}"""
                .formatted(ana.id(), UUID.randomUUID())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.assignment.exercise-not-found"));
        assign(maria, templateId, """
                {"clientId": "%s", "changes": [null]}""".formatted(ana.id())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.assignment.exercise-not-found"));
        assign(maria, templateId, """
                {"clientId": "%s", "startDate": "2020-01-01"}""".formatted(ana.id()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("coaching.assignment.start-date-invalid"));
        assign(ana, templateId, """
                {"clientId": "%s"}""".formatted(ana.id())).andExpect(status().isForbidden());
    }

    @Test
    void theClientKeepsTheirPlanWhenTheCoachDeletesTheirAccount() throws Exception {
        var maria = register("COACH");
        var ana = clientOf(maria);
        String templateId = JsonPath.read(createTemplate(maria), "$.id");
        assign(maria, templateId, """
                {"clientId": "%s"}""".formatted(ana.id())).andExpect(status().isCreated());

        delete(maria);

        myPlan(ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.name").value("Strength"))
                .andExpect(jsonPath("$.plan.weeks[0].days[0].exercises[0].sets").value(3))
                .andExpect(jsonPath("$.coachId").value(not(maria.id())));        // nothing points to Maria any more
        assertThat(rowsAbout(maria)).isZero();

        delete(ana);                                                             // the plan goes with its client
        assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching.plan_assignment WHERE client_id = ?::uuid",
                Integer.class, ana.id())).isZero();
    }

    private void delete(Account account) throws Exception {
        mvc.perform(post("/api/v1/me/delete").header("Authorization", "Bearer " + account.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"password": "gym-2026"}""")).andExpect(status().is2xxSuccessful());
    }

    private Integer rowsAbout(Account coach) {
        return jdbc.queryForObject("""
                SELECT (SELECT count(*) FROM coaching.plan_assignment WHERE coach_id = u.id)
                     + (SELECT count(*) FROM coaching.plan_template WHERE owner_id = u.id)
                FROM (SELECT ?::uuid AS id) u""", Integer.class, coach.id());
    }

    private Account clientOf(Account coach) throws Exception {
        var client = register("CLIENT");
        String id = JsonPath.read(invite(coach, client).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/v1/me/coaches/" + id + "/accept").header("Authorization", "Bearer " + client.token()))
                .andExpect(status().isOk());
        return client;
    }

    private ResultActions invite(Account coach, Account client) throws Exception {
        return mvc.perform(post("/api/v1/coach/clients").header("Authorization", "Bearer " + coach.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s"}""".formatted(client.email())));
    }

    private String createTemplate(Account coach) throws Exception {
        return mvc.perform(post("/api/v1/coach/templates").header("Authorization", "Bearer " + coach.token())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name": "Strength", "weeks": [{"days": [{"name": "A", "exercises": [
                                  {"exerciseId": "%s", "sets": 3, "minReps": 5}]}]}]}""".formatted(SQUAT)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private ResultActions assign(Account coach, String templateId, String json) throws Exception {
        return mvc.perform(post("/api/v1/coach/templates/" + templateId + "/assign")
                .header("Authorization", "Bearer " + coach.token())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions myPlan(Account client) throws Exception {
        return mvc.perform(get("/api/v1/me/plan").header("Authorization", "Bearer " + client.token()));
    }

    private Account register(String role) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String credentials = """
                {"email": "%s", "password": "gym-2026", "role": "%s"}""".formatted(email, role);
        String id = JsonPath.read(mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(credentials)).andReturn().getResponse().getContentAsString(), "$.userId");
        return new Account(id, email, JsonPath.read(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(credentials)).andReturn().getResponse()
                .getContentAsString(), "$.accessToken"));
    }
}
