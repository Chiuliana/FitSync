package com.fitsync.social.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PrivacySettingJpaRepository extends JpaRepository<PrivacySettingJpaEntity, PrivacySettingJpaEntity.Key> {

    List<PrivacySettingJpaEntity> findByUserId(UUID userId);
}
