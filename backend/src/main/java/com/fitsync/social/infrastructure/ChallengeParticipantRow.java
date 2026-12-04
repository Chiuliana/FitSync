package com.fitsync.social.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/**
 * One row of {@code social.challenge_participant} (FR-22). An {@code @Embeddable}, not an entity: a participant has
 * no identity of their own outside their challenge.
 */
@Embeddable
class ChallengeParticipantRow {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 7)
    private String status;

    @Column(nullable = false)
    private int workouts;

    /** Required by JPA. */
    protected ChallengeParticipantRow() {
    }

    ChallengeParticipantRow(UUID userId, String status, int workouts) {
        this.userId = userId;
        this.status = status;
        this.workouts = workouts;
    }

    UUID getUserId() {
        return userId;
    }

    String getStatus() {
        return status;
    }

    int getWorkouts() {
        return workouts;
    }
}
