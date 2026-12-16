package com.fitsync.social.infrastructure;

import java.time.LocalDate;
import java.util.Collection;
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

    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE c.status IN :statuses AND c.startDate <= :day
              AND EXISTS (SELECT 1 FROM ChallengeJpaEntity c2 JOIN c2.participants p
                          WHERE c2 = c AND p.userId = :user)""")
    List<ChallengeJpaEntity> findStartedByParticipant(@Param("user") UUID user, @Param("day") LocalDate day,
                                                      @Param("statuses") Collection<String> statuses);

    List<ChallengeJpaEntity> findByStatusInAndStartDateLessThanEqual(Collection<String> statuses, LocalDate date);

    List<ChallengeJpaEntity> findByStatus(String status);
}
