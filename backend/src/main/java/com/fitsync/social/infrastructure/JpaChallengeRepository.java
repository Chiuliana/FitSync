package com.fitsync.social.infrastructure;

import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeGoal;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeParticipant;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.ChallengeStatus;
import com.fitsync.social.domain.ChallengeType;
import com.fitsync.social.domain.ParticipantStatus;
import com.fitsync.social.domain.UserId;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Stores challenges and their participants in PostgreSQL, schema {@code social} (FR-22). */
@Component
class JpaChallengeRepository implements ChallengeRepository {

    private static final List<String> NOT_OVER = List.of(ChallengeStatus.DRAFT.name(), ChallengeStatus.INVITING.name(),
            ChallengeStatus.ACTIVE.name());

    private final ChallengeJpaRepository jpa;

    JpaChallengeRepository(ChallengeJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void save(Challenge challenge) {
        var goal = challenge.goal();
        jpa.save(new ChallengeJpaEntity(challenge.id().value(), challenge.creatorId().value(), goal.type().name(),
                goal.workouts(), goal.days(), challenge.startDate(), challenge.status().name(), challenge.createdAt(),
                challenge.participants().stream()
                        .map(p -> new ChallengeParticipantRow(p.userId().value(), p.status().name(), p.workouts()))
                        .toList()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Challenge> findById(ChallengeId id) {
        return jpa.findById(id.value()).map(JpaChallengeRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Challenge> findByUser(UserId user) {
        return jpa.findByParticipant(user.value()).stream().map(JpaChallengeRepository::toDomain).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Challenge> findForChange(ChallengeId id) {
        return jpa.findByIdForUpdate(id.value()).map(JpaChallengeRepository::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Challenge> findByUserForChange(UserId user) {
        return jpa.findByParticipantForUpdate(user.value()).stream().map(JpaChallengeRepository::toDomain).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Challenge> findStartedByUserForChange(UserId user, LocalDate day) {
        return jpa.findStartedByParticipantForUpdate(user.value(), day, NOT_OVER).stream()
                .map(JpaChallengeRepository::toDomain).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Challenge> findStartedForChange(LocalDate today) {
        return jpa.findStartedForUpdate(today, NOT_OVER).stream().map(JpaChallengeRepository::toDomain).toList();
    }

    private static Challenge toDomain(ChallengeJpaEntity row) {
        return Challenge.reconstitute(new ChallengeId(row.getId()), new UserId(row.getCreatorId()),
                new ChallengeGoal(ChallengeType.valueOf(row.getType()), row.getTargetWorkouts(), row.getDays()),
                row.getStartDate(), row.getCreatedAt(), ChallengeStatus.valueOf(row.getStatus()),
                row.getParticipants().stream()
                        .map(p -> ChallengeParticipant.reconstitute(new UserId(p.getUserId()),
                                ParticipantStatus.valueOf(p.getStatus()), p.getWorkouts()))
                        .toList());
    }
}
