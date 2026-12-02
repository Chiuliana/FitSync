package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.Weight;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** The catalogue adapter against a real PostgreSQL, filled by the Training Flyway migrations (FR-04, FR-29). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaExerciseRepositoryTest {

    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));

    @Autowired
    JpaExerciseRepository exercises;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void theSeedFillsTheCatalogueSortedByName() {
        var all = exercises.findAll();

        assertThat(all).hasSize(24);
        assertThat(all).extracting(Exercise::name).isSorted();
        assertThat(all).extracting(Exercise::type).contains(ExerciseType.COMPOUND, ExerciseType.ISOLATION);
        assertThat(all).extracting(Exercise::muscleGroup).containsAll(java.util.EnumSet.allOf(MuscleGroup.class));
    }

    @Test
    void loadsAnExerciseWithEveryField() {
        var squat = exercises.findById(SQUAT).orElseThrow();

        assertThat(squat.name()).isEqualTo("Barbell Back Squat");
        assertThat(squat.muscleGroup()).isEqualTo(MuscleGroup.QUADRICEPS);
        assertThat(squat.equipment()).isEqualTo(Equipment.BARBELL);
        assertThat(squat.type()).isEqualTo(ExerciseType.COMPOUND);
        assertThat(squat.weightStep()).isEqualTo(Weight.of("2.5"));
    }

    @Test
    void anUnknownIdFindsNothing() {
        assertThat(exercises.findById(new ExerciseId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void theCatalogueLivesInTheTrainingSchemaWithItsOwnMigrationHistory() {
        // The catalogue's own migrations (V1 table, V2 seed); later Training migrations must not break this test.
        var versions = jdbc.queryForList(
                "SELECT version FROM training.flyway_schema_history WHERE type = 'SQL' AND success", String.class);

        assertThat(versions).contains("1", "2");
    }
}
