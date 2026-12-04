package com.fitsync.social.infrastructure;

import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.FriendshipStatus;
import com.fitsync.social.domain.UserId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Stores friendships in PostgreSQL, schema {@code social}. */
@Component
class JpaFriendshipRepository implements FriendshipRepository {

    private static final List<String> LIVE = List.of(FriendshipStatus.PENDING.name(), FriendshipStatus.ACCEPTED.name());

    private final FriendshipJpaRepository jpa;

    JpaFriendshipRepository(FriendshipJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void delete(FriendshipId id) {
        jpa.deleteById(id.value());
    }

    @Override
    @Transactional
    public void save(Friendship friendship) {
        jpa.save(new FriendshipJpaEntity(friendship.id().value(), friendship.requesterId().value(),
                friendship.addresseeId().value(), friendship.status().name(), friendship.requestedAt(),
                friendship.respondedAt().orElse(null)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Friendship> findById(FriendshipId id) {
        return jpa.findById(id.value()).map(JpaFriendshipRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Friendship> findLiveBetween(UserId one, UserId other) {
        return jpa.findBetween(one.value(), other.value(), LIVE).map(JpaFriendshipRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Friendship> findByUser(UserId user) {
        return jpa.findByUser(user.value()).stream().map(JpaFriendshipRepository::toDomain).toList();
    }

    private static Friendship toDomain(FriendshipJpaEntity row) {
        return Friendship.reconstitute(new FriendshipId(row.getId()), new UserId(row.getRequesterId()),
                new UserId(row.getAddresseeId()), FriendshipStatus.valueOf(row.getStatus()), row.getRequestedAt(),
                row.getRespondedAt());
    }
}
