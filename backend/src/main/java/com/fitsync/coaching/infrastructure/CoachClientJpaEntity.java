package com.fitsync.coaching.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One row of {@code coaching.coach_client}. */
@Entity
@Table(name = "coach_client", schema = "coaching")
class CoachClientJpaEntity {

    @Id
    private UUID id;

    @Column(name = "coach_id", nullable = false)
    private UUID coachId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(nullable = false, length = 10)
    private String status;

    @Column(name = "invited_at", nullable = false)
    private Instant invitedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    /** Required by JPA. */
    protected CoachClientJpaEntity() {
    }

    CoachClientJpaEntity(UUID id, UUID coachId, UUID clientId, String status, Instant invitedAt, Instant respondedAt,
                         Instant endedAt) {
        this.id = id;
        this.coachId = coachId;
        this.clientId = clientId;
        this.status = status;
        this.invitedAt = invitedAt;
        this.respondedAt = respondedAt;
        this.endedAt = endedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getCoachId() {
        return coachId;
    }

    UUID getClientId() {
        return clientId;
    }

    String getStatus() {
        return status;
    }

    Instant getInvitedAt() {
        return invitedAt;
    }

    Instant getRespondedAt() {
        return respondedAt;
    }

    Instant getEndedAt() {
        return endedAt;
    }
}
