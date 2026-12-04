package com.fitsync.social.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** In-memory stand-ins for the Social ports, for plain unit tests. */
final class SocialFakes {

    static final class Friendships implements FriendshipRepository {
        final Map<FriendshipId, Friendship> saved = new LinkedHashMap<>();

        @Override
        public void delete(FriendshipId id) {
            saved.remove(id);
        }

        @Override
        public void save(Friendship friendship) {
            saved.put(friendship.id(), friendship);
        }

        @Override
        public Optional<Friendship> findById(FriendshipId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public Optional<Friendship> findLiveBetween(UserId one, UserId other) {
            return saved.values().stream()
                    .filter(f -> f.status().isLive() && f.involves(one) && f.involves(other)).findFirst();
        }

        @Override
        public List<Friendship> findByUser(UserId user) {
            return saved.values().stream().filter(f -> f.involves(user)).toList();
        }
    }

    static final class Coaches implements CoachDirectory {
        private final Set<List<UserId>> links = new HashSet<>();

        void link(UserId coach, UserId client) {
            links.add(List.of(coach, client));
        }

        @Override
        public boolean isCoachOf(UserId coach, UserId client) {
            return links.contains(List.of(coach, client));
        }
    }

    static final class Settings implements PrivacySettingsRepository {
        private final Map<UserId, Map<DataType, Visibility>> rows = new HashMap<>();

        @Override
        public PrivacySettings findByUser(UserId user) {
            return PrivacySettings.reconstitute(user, rows.getOrDefault(user, Map.of()));
        }

        @Override
        public void save(PrivacySettings settings) {
            rows.put(settings.userId(), settings.levels());
        }
    }

    private SocialFakes() {
    }
}
