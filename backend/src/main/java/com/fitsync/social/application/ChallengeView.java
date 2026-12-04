package com.fitsync.social.application;

import com.fitsync.social.domain.Challenge;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A challenge as the API shows it (FR-22): its goal, dates, stage and every participant with their progress.
 *
 * @param status DRAFT, INVITING, ACTIVE, FINISHED or CANCELLED
 */
public record ChallengeView(UUID id, String type, int workouts, int days, LocalDate startDate, LocalDate endDate,
                            String status, UUID creatorId, Instant createdAt, List<Participant> participants) {

    /**
     * @param status      INVITED or JOINED
     * @param workouts    the workouts counted so far
     * @param reachedGoal whether they already did the number of workouts the goal asks for
     */
    public record Participant(UUID userId, String email, String status, int workouts, boolean reachedGoal) {
    }

    static ChallengeView of(Challenge challenge, Map<UUID, String> emails) {
        var goal = challenge.goal();
        return new ChallengeView(challenge.id().value(), goal.type().name(), goal.workouts(), goal.days(),
                challenge.startDate(), challenge.endDate(), challenge.status().name(), challenge.creatorId().value(),
                challenge.createdAt(), challenge.participants().stream()
                .map(p -> new Participant(p.userId().value(), emails.get(p.userId().value()), p.status().name(),
                        p.workouts(), p.reached(goal)))
                .toList());
    }
}
