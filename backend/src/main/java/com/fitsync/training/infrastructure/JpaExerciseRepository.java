package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Adapter: implements the domain's {@link ExerciseRepository} port with JPA and PostgreSQL. */
@Component
class JpaExerciseRepository implements ExerciseRepository {

    private final ExerciseJpaRepository jpa;

    JpaExerciseRepository(ExerciseJpaRepository jpa) {
        this.jpa = jpa;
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
