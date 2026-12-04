package com.fitsync.social.infrastructure;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A row of {@code social.challenge} with its participants (FR-22). {@code @OrderColumn} writes each participant's
 * place in the list to {@code position}, so they load back in the same order: the creator first.
 */
@Entity
@Table(name = "challenge", schema = "social")
class ChallengeJpaEntity {

    @Id
    private UUID id;

    @Column(name = "creator_id", nullable = false)
    private UUID creatorId;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(name = "target_workouts", nullable = false)
    private int targetWorkouts;

    @Column(nullable = false)
    private int days;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(nullable = false, length = 10)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "challenge_participant", schema = "social",
            joinColumns = @JoinColumn(name = "challenge_id"))
    @OrderColumn(name = "position")
    private List<ChallengeParticipantRow> participants = new ArrayList<>();

    /** Required by JPA. */
    protected ChallengeJpaEntity() {
    }

    ChallengeJpaEntity(UUID id, UUID creatorId, String type, int targetWorkouts, int days, LocalDate startDate,
                       String status, Instant createdAt, List<ChallengeParticipantRow> participants) {
        this.id = id;
        this.creatorId = creatorId;
        this.type = type;
        this.targetWorkouts = targetWorkouts;
        this.days = days;
        this.startDate = startDate;
        this.status = status;
        this.createdAt = createdAt;
        this.participants = new ArrayList<>(participants);
    }

    UUID getId() {
        return id;
    }

    UUID getCreatorId() {
        return creatorId;
    }

    String getType() {
        return type;
    }

    int getTargetWorkouts() {
        return targetWorkouts;
    }

    int getDays() {
        return days;
    }

    LocalDate getStartDate() {
        return startDate;
    }

    String getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    List<ChallengeParticipantRow> getParticipants() {
        return participants;
    }
}
