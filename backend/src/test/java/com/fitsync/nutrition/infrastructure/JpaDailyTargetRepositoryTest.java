package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.nutrition.domain.ActivityLevel;
import com.fitsync.nutrition.domain.BmrFormula;
import com.fitsync.nutrition.domain.BodyStats;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.EnergyExpenditure;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.KatchMcArdle;
import com.fitsync.nutrition.domain.MifflinStJeor;
import com.fitsync.nutrition.domain.NutritionTarget;
import com.fitsync.nutrition.domain.Sex;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The daily-target adapter against a real PostgreSQL (FR-12, FR-13). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaDailyTargetRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-03T08:00:00Z");

    @Autowired
    JpaDailyTargetRepository targets;

    @Autowired
    JdbcTemplate jdbc;

    private final ClientId ana = new ClientId(UUID.randomUUID());

    @Test
    void savesATargetAndReplacesItWhenSetAgain() {
        targets.save(target(BodyStats.of(Sex.FEMALE, 30, 165, "60"), new MifflinStJeor(), Goal.MAINTAIN));
        var katch = target(BodyStats.of(Sex.FEMALE, 30, 165, "60").withBodyFat("25.5"), new KatchMcArdle(), Goal.CUT);

        targets.save(katch);

        var found = targets.findByOwner(ana).orElseThrow();
        assertThat(found.formula()).isEqualTo(katch.formula());
        assertThat(found.bodyFatPercent()).hasValueSatisfying(fat -> assertThat(fat).isEqualByComparingTo("25.5"));
        assertThat(found.goal()).isEqualTo(Goal.CUT);
        assertThat(found.energy()).isEqualTo(katch.energy());
        assertThat(found.target()).isEqualTo(katch.target());
        assertThat(found.waterMl()).isEqualTo(2100);
        assertThat(found.calculatedAt()).isEqualTo(NOW);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM nutrition.daily_target WHERE owner_id = ?",
                Integer.class, ana.value())).isEqualTo(1);
        assertThat(targets.findByOwner(new ClientId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void theDatabaseRefusesKatchMcArdleWithoutBodyFat() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO nutrition.daily_target VALUES (?, 'KATCH_MCARDLE', NULL,"
                + " 'CUT', 60, 1342, 2080, 1664, 132, 180, 46, 2100, now())", UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private DailyTarget target(BodyStats body, BmrFormula formula, Goal goal) {
        var energy = EnergyExpenditure.of(formula, body, ActivityLevel.MODERATE).orElseThrow();
        return DailyTarget.calculated(ana, body, energy, NutritionTarget.calculate(energy, body.weightKg(),
                goal.factory()), NOW);
    }
}
