package com.fitsync.training.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PersonalRecordJpaRepository extends JpaRepository<PersonalRecordJpaEntity, PersonalRecordJpaEntity.Key> {

    List<PersonalRecordJpaEntity> findByClientId(UUID clientId);
}
