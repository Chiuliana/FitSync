package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.LinkStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link CoachClientRepository} port with JPA and PostgreSQL. */
@Component
class JpaCoachClientRepository implements CoachClientRepository {

    private static final List<String> LIVE = List.of(LinkStatus.PENDING.name(), LinkStatus.ACTIVE.name());

    private final CoachClientJpaRepository jpa;

    JpaCoachClientRepository(CoachClientJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void save(CoachClient link) {
        jpa.save(new CoachClientJpaEntity(link.id().value(), link.coachId().value(), link.clientId().value(),
                link.status().name(), link.invitedAt(), link.respondedAt().orElse(null),
                link.endedAt().orElse(null)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CoachClient> findById(CoachClientId id) {
        return jpa.findById(id.value()).map(JpaCoachClientRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachClient> findByCoach(CoachId coach) {
        return jpa.findByCoachIdOrderByInvitedAtDesc(coach.value()).stream()
                .map(JpaCoachClientRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoachClient> findByClient(ClientId client) {
        return jpa.findByClientIdOrderByInvitedAtDesc(client.value()).stream()
                .map(JpaCoachClientRepository::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CoachClient> findLive(CoachId coach, ClientId client) {
        return jpa.findByCoachIdAndClientIdAndStatusIn(coach.value(), client.value(), LIVE)
                .map(JpaCoachClientRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CoachClient> findActiveByClient(ClientId client) {
        return jpa.findByClientIdAndStatus(client.value(), LinkStatus.ACTIVE.name())
                .map(JpaCoachClientRepository::toDomain);
    }

    private static CoachClient toDomain(CoachClientJpaEntity row) {
        return CoachClient.reconstitute(new CoachClientId(row.getId()), new CoachId(row.getCoachId()),
                new ClientId(row.getClientId()), LinkStatus.valueOf(row.getStatus()), row.getInvitedAt(),
                row.getRespondedAt(), row.getEndedAt());
    }
}
