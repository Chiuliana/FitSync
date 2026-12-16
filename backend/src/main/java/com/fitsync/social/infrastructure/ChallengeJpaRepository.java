package com.fitsync.social.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ChallengeJpaRepository extends JpaRepository<ChallengeJpaEntity, UUID> {

    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE EXISTS (SELECT 1 FROM ChallengeJpaEntity c2 JOIN c2.participants p
                          WHERE c2 = c AND p.userId = :user)
            ORDER BY c.createdAt DESC""")
    List<ChallengeJpaEntity> findByParticipant(@Param("user") UUID user);

    /**
     * {@code SELECT ... FOR UPDATE}, like the three below: PostgreSQL locks the challenge's row until the transaction
     * ends. Several challenges are locked in the order of their ids, so two transactions cannot block each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ChallengeJpaEntity c WHERE c.id = :id")
    Optional<ChallengeJpaEntity> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE EXISTS (SELECT 1 FROM ChallengeJpaEntity c2 JOIN c2.participants p
                          WHERE c2 = c AND p.userId = :user)
            ORDER BY c.id""")
    List<ChallengeJpaEntity> findByParticipantForUpdate(@Param("user") UUID user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE c.status IN :statuses AND c.startDate <= :day
              AND EXISTS (SELECT 1 FROM ChallengeJpaEntity c2 JOIN c2.participants p
                          WHERE c2 = c AND p.userId = :user)
            ORDER BY c.id""")
    List<ChallengeJpaEntity> findStartedByParticipantForUpdate(@Param("user") UUID user, @Param("day") LocalDate day,
                                                               @Param("statuses") Collection<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM ChallengeJpaEntity c
            WHERE c.status IN :statuses AND c.startDate <= :day
            ORDER BY c.id""")
    List<ChallengeJpaEntity> findStartedForUpdate(@Param("day") LocalDate day,
                                                  @Param("statuses") Collection<String> statuses);
}
