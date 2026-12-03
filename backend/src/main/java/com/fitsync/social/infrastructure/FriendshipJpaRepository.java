package com.fitsync.social.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface FriendshipJpaRepository extends JpaRepository<FriendshipJpaEntity, UUID> {

    /** The friendship between the two people with one of these statuses, whoever asked. */
    @Query("""
            SELECT f FROM FriendshipJpaEntity f
            WHERE f.status IN :statuses
              AND ((f.requesterId = :one AND f.addresseeId = :other)
                OR (f.requesterId = :other AND f.addresseeId = :one))""")
    Optional<FriendshipJpaEntity> findBetween(@Param("one") UUID one, @Param("other") UUID other,
                                              @Param("statuses") Collection<String> statuses);

    @Query("""
            SELECT f FROM FriendshipJpaEntity f
            WHERE f.requesterId = :user OR f.addresseeId = :user
            ORDER BY f.requestedAt DESC""")
    List<FriendshipJpaEntity> findByUser(@Param("user") UUID user);
}
