package com.fitsync.training.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data generates {@code SELECT ... ORDER BY name} from the method name. */
interface ExerciseJpaRepository extends JpaRepository<ExerciseJpaEntity, UUID> {

    List<ExerciseJpaEntity> findAllByOrderByNameAsc();
}
