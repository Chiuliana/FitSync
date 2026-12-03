package com.fitsync.metrics.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code metrics.body_weight}; used only by {@link JpaBodyWeightRepository}. */
interface BodyWeightJpaRepository extends JpaRepository<BodyWeightJpaEntity, UUID> {

    Optional<BodyWeightJpaEntity> findByOwnerIdAndWeighInDate(UUID ownerId, LocalDate weighInDate);

    List<BodyWeightJpaEntity> findByOwnerIdAndWeighInDateBetweenOrderByWeighInDateAsc(UUID ownerId, LocalDate from,
                                                                                      LocalDate to);

    Optional<BodyWeightJpaEntity> findFirstByOwnerIdOrderByWeighInDateDesc(UUID ownerId);
}
