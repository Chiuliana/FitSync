package com.fitsync.coaching.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.coaching.application.PlanTemplateView;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.Prescription;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The plan-template adapter against a real PostgreSQL (FR-16). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaPlanTemplateRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");
    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));
    private static final ExerciseId BENCH = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000002"));

    @Autowired
    JpaPlanTemplateRepository templates;

    @Autowired
    JdbcTemplate jdbc;

    private final CoachId maria = new CoachId(UUID.randomUUID());

    @Test
    void savesTheWholeTreeAndLoadsItBackInOrderWithItsIds() {
        var template = PlanTemplate.builder(maria, "Upper / lower", NOW)
                .week()
                    .day("Upper").exercise(BENCH, Prescription.of(3, 8, 12)).exercise(SQUAT, Prescription.of(2, 10))
                    .day("Lower").exercise(SQUAT, Prescription.of(5, 5))
                .week()
                    .day("Upper").exercise(BENCH, Prescription.of(4, 8, 12))
                .build().orElseThrow();

        templates.add(template);

        var loaded = templates.findById(template.id()).orElseThrow();
        assertThat(PlanTemplateView.of(loaded)).isEqualTo(PlanTemplateView.of(template));   // every id, value, order
        assertThat(loaded.isOwnedBy(maria)).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM coaching.plan_exercise e JOIN coaching.plan_day d"
                + " ON d.id = e.day_id JOIN coaching.plan_week w ON w.id = d.week_id WHERE w.template_id = ?",
                Integer.class, template.id().value())).isEqualTo(4);
    }

    @Test
    void findsTheCoachsTemplatesByName() {
        templates.add(oneDay("Strength"));
        templates.add(oneDay("Hypertrophy"));

        assertThat(templates.findByOwner(maria)).extracting(PlanTemplate::name)
                .containsExactly("Hypertrophy", "Strength");
        assertThat(templates.findByOwner(new CoachId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void theDatabaseRefusesAnImpossiblePrescription() {
        var template = oneDay("Checked");
        templates.add(template);
        var dayId = template.weeks().getFirst().days().getFirst().id().value();

        assertThatThrownBy(() -> jdbc.update("INSERT INTO coaching.plan_exercise VALUES (?, ?, 1, ?, 3, 12, 8)",
                UUID.randomUUID(), dayId, SQUAT.value())).isInstanceOf(DataIntegrityViolationException.class);
    }

    private PlanTemplate oneDay(String name) {
        return PlanTemplate.builder(maria, name, NOW).week().day("Full body").exercise(SQUAT, Prescription.of(3, 5))
                .build().orElseThrow();
    }
}
