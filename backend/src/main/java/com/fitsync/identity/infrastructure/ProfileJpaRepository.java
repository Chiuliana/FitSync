package com.fitsync.identity.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for profiles; {@code findById} and {@code save} are all that is needed. */
interface ProfileJpaRepository extends JpaRepository<ProfileJpaEntity, UUID> {
}
