package com.fitsync.social.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ChallengeJpaRepository extends JpaRepository<ChallengeJpaEntity, UUID> {

    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE EXISTS (SELECT 1 FROM ChallengeJpaEntity c2 JOIN c2.participants p
                          WHERE c2 = c AND p.userId = :user)
            ORDER BY c.createdAt DESC""")
    List<ChallengeJpaEntity> findByParticipant(@Param("user") UUID user);
}
