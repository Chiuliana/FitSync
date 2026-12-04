package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitsync.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * The demo data (week 9) as the app sees it: the application starts with the {@code demo} profile on its own empty
 * database (the profile gives this test its own Spring context, and with it its own PostgreSQL container), and every
 * screen of the demo flow is read back through the real API. This proves the hand-written SQL fits the modules'
 * mappings and rules, not just the tables.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class DemoDataSeederTest {

    private static final String ANA = "a0000000-0000-0000-0000-000000000002";
    private static final String BENCH = "e0000000-0000-0000-0000-000000000002";

    @Autowired
    MockMvc mvc;

    @Autowired
    DemoDataSeeder seeder;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void theClientsDayHasAPlanMealsWaterAndWeight() throws Exception {
        var ana = signIn("ana@fitsync.test");

        var today = jdbc.queryForObject("SELECT current_date", LocalDate.class);         // the seed's own "today"
        read(ana, "/api/v1/dashboard?date=" + today)
                .andExpect(jsonPath("$.goal").value("CUT"))
                .andExpect(jsonPath("$.nutrition.targetKcal").value(1721))
                .andExpect(jsonPath("$.nutrition.kcal").value(greaterThan(0.0)))
                .andExpect(jsonPath("$.nutrition.waterMl").value(1000))                // two glasses so far today
                .andExpect(jsonPath("$.training.workouts").value(0))                   // today's is for the demo
                .andExpect(jsonPath("$.weight.kg").value(notNullValue()));
        read(ana, "/api/v1/me/plan")
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.plan.name").value("Strength basics · 3 days"));
        read(ana, "/api/v1/body-weight").andExpect(jsonPath("$.days.length()").value(greaterThan(20)));
        // The calendar month around two weeks ago shares at least 14 days with the seeded four weeks, whatever today
        // is, and Ana trains three times a week.
        read(ana, "/api/v1/reports/monthly?date=" + LocalDate.now(ZoneOffset.UTC).minusDays(14))
                .andExpect(jsonPath("$.summary.workouts").value(greaterThanOrEqualTo(5)));
        read(ana, "/api/v1/recipes").andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void theClientHasAWorkoutHistoryWithRecordsAndSuggestions() throws Exception {
        var ana = signIn("ana@fitsync.test");

        read(ana, "/api/v1/exercises/" + BENCH + "/history")
                .andExpect(jsonPath("$.maxWeight.weightKg").value(notNullValue()))
                .andExpect(jsonPath("$.workouts.length()").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.workouts[0].sets.length()").value(4));             // a warm-up and three
        read(ana, "/api/v1/exercises/" + BENCH + "/suggestion").andExpect(jsonPath("$.reason").value("INCREASE"));
        read(ana, "/api/v1/notifications")
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.read == false)].type", hasItem("PERSONAL_RECORD")));
    }

    @Test
    void theCoachHasClientsAndSuggestionsToReview() throws Exception {
        var maria = signIn("maria@fitsync.test");

        read(maria, "/api/v1/coach/clients")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[?(@.status == 'PENDING')].clientEmail", hasItem("dan@fitsync.test")));
        read(maria, "/api/v1/coach/suggestions")                                       // only what waits for her
                .andExpect(jsonPath("$[*].status", everyItem(is("PROPOSED"))))
                .andExpect(jsonPath("$[*].exerciseName", hasItem("Barbell Bench Press")))
                .andExpect(jsonPath("$[*].clientEmail", hasItem("radu@fitsync.test")))
                .andExpect(jsonPath("$[*].exerciseName", not(hasItem("Barbell Back Squat"))));   // already approved
        read(maria, "/api/v1/coach/clients/" + ANA + "/progress")
                .andExpect(jsonPath("$.recentWorkouts.length()").value(greaterThan(0)));
    }

    @Test
    void friendsSeeWhatTheClientSharesAndTheChallenges() throws Exception {
        var ana = signIn("ana@fitsync.test");
        var dan = signIn("dan@fitsync.test");

        read(dan, "/api/v1/users/" + ANA + "/progress")                                // through the privacy Proxy
                .andExpect(jsonPath("$.workouts.visible").value(true))
                .andExpect(jsonPath("$.weight.visible").value(false));                 // Ana shares it with her coach
        read(ana, "/api/v1/friends")
                .andExpect(jsonPath("$[?(@.status == 'ACCEPTED')].friendEmail", hasItem("dan@fitsync.test")))
                .andExpect(jsonPath("$[?(@.status == 'PENDING')].direction", hasItem("RECEIVED")));
        read(ana, "/api/v1/challenges")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[?(@.status == 'ACTIVE')].participants[0].workouts", hasItem(greaterThan(0))))
                .andExpect(jsonPath("$[?(@.status == 'INVITING')].participants[1].status", hasItem("INVITED")));
    }

    @Test
    void theAdministratorSignsInReadsTheCatalogueAndIsKeptOutOfClientAndCoachData() throws Exception {
        var admin = signIn("admin@fitsync.test");                                      // FR-02: the third role

        read(admin, "/api/v1/exercises").andExpect(jsonPath("$.length()", greaterThan(0)));
        mvc.perform(get("/api/v1/dashboard").header("Authorization", "Bearer " + admin))
                .andExpect(status().isForbidden());                                    // a client's screen
        mvc.perform(get("/api/v1/coach/clients").header("Authorization", "Bearer " + admin))
                .andExpect(status().isForbidden());                                    // a coach's screen
    }

    @Test
    void thePhaseTwoFeaturesHaveDemoData() throws Exception {
        var ana = signIn("ana@fitsync.test");
        var maria = signIn("maria@fitsync.test");
        var admin = signIn("admin@fitsync.test");

        read(ana, "/api/v1/exercises/" + BENCH + "/history")                           // FR-08: all three records
                .andExpect(jsonPath("$.estimatedOneRepMax.weightKg").value(notNullValue()))
                .andExpect(jsonPath("$.bestVolume.weightKg").value(notNullValue()));
        read(ana, "/api/v1/body-measurements?days=60").andExpect(jsonPath("$.length()").value(4));     // FR-14
        read(ana, "/api/v1/me/session-comments").andExpect(jsonPath("$.length()").value(2));            // FR-18
        read(maria, "/api/v1/coach/clients/" + ANA + "/comments").andExpect(jsonPath("$.length()").value(2));
        read(ana, "/api/v1/blocks").andExpect(jsonPath("$[0].email").value("lena@fitsync.test"));      // FR-19
        read(ana, "/api/v1/me/notification-preferences")                                                 // FR-25
                .andExpect(jsonPath("$.preferences.PROGRESSION_SUGGESTION.EMAIL").value(false))
                .andExpect(jsonPath("$.preferences.PROGRESSION_SUGGESTION.IN_APP").value(true));
        read(admin, "/api/v1/admin/users")                                                               // FR-29
                .andExpect(jsonPath("$[?(@.email == 'lena@fitsync.test')].status", hasItem("SUSPENDED")));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(
                        "{\"email\": \"lena@fitsync.test\", \"password\": \"" + DemoDataSeeder.PASSWORD + "\"}"))
                .andExpect(status().isForbidden());                                    // suspended
    }

    @Test
    void loadsOnlyOnce() {
        assertThat(seeder.seed()).isFalse();                                           // the app already loaded it
        assertThat(jdbc.queryForObject("SELECT count(*) FROM identity.user_account WHERE email LIKE '%@fitsync.test'",
                Integer.class)).isEqualTo(6);
    }

    private String signIn(String email) throws Exception {
        var body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s", "password": "%s"}""".formatted(email, DemoDataSeeder.PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions read(String token, String path) throws Exception {
        return mvc.perform(get(path).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }
}
