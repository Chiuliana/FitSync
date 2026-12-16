package com.fitsync.social.application;

import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.ChallengeStatus;
import com.fitsync.social.domain.UserId;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A {@link ChallengeRepository} in memory, for the handler tests; counts the saves. */
final class InMemoryChallenges implements ChallengeRepository {

    final Map<ChallengeId, Challenge> saved = new LinkedHashMap<>();
    int saves;

    @Override
    public void save(Challenge challenge) {
        saved.put(challenge.id(), challenge);
        saves++;
    }

    @Override
    public Optional<Challenge> findById(ChallengeId id) {
        return Optional.ofNullable(saved.get(id));
    }

    @Override
    public List<Challenge> findByUser(UserId user) {
        return saved.values().stream().filter(c -> c.involves(user))
                .sorted(Comparator.comparing(Challenge::createdAt).reversed()).toList();
    }

    @Override
    public List<Challenge> findStartedByUser(UserId user, LocalDate day) {
        return saved.values().stream().filter(c -> c.status() != ChallengeStatus.FINISHED
                && c.status() != ChallengeStatus.CANCELLED && !c.startDate().isAfter(day) && c.involves(user)).toList();
    }

    @Override
    public List<Challenge> findDueToStart(LocalDate today) {
        return saved.values().stream()
                .filter(c -> c.status() == ChallengeStatus.DRAFT || c.status() == ChallengeStatus.INVITING)
                .filter(c -> !c.startDate().isAfter(today)).toList();
    }

    @Override
    public List<Challenge> findActive() {
        return saved.values().stream().filter(c -> c.status() == ChallengeStatus.ACTIVE).toList();
    }
}
