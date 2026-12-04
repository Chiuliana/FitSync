package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Adapter: implements the domain's {@link ExerciseRepository} port with JPA and PostgreSQL. */
@Component
class JpaExerciseRepository implements ExerciseRepository {

    private final ExerciseJpaRepository jpa;
    private final JdbcClient jdbc;

    JpaExerciseRepository(ExerciseJpaRepository jpa, JdbcClient jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    @Override
    public void save(Exercise exercise) {
        jdbc.sql("""
                        INSERT INTO training.exercise (id, name, muscle_group, equipment, type, weight_step_kg)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, muscle_group = EXCLUDED.muscle_group,
                            equipment = EXCLUDED.equipment, type = EXCLUDED.type,
                            weight_step_kg = EXCLUDED.weight_step_kg""")
                .params(exercise.id().value(), exercise.name(), exercise.muscleGroup().name(),
                        exercise.equipment().name(), exercise.type().name(), exercise.weightStep().kg())
                .update();
    }

    @Override
    public List<Exercise> findAll() {
        return jpa.findAllByOrderByNameAsc().stream().map(ExerciseMapper::toDomain).toList();
    }

    @Override
    public Optional<Exercise> findById(ExerciseId id) {
        return jpa.findById(id.value()).map(ExerciseMapper::toDomain);
    }
}
