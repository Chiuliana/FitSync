package com.fitsync.coaching.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * A client's progress as their coach sees it (FR-18; screen {@code CoachClientReport} of the UI design; the session
 * comments come from {@code GetSessionCommentsHandler}).
 *
 * @param bodyWeight          the latest weigh-in; {@code null} when the client never weighed in
 * @param workoutsLast7Days   workouts completed in the last 7 days
 * @param weeklyVolume        the last {@value GetClientProgressHandler#WEEKS} weeks (Monday to Sunday), the oldest
 *                            first; a week without workouts is shown with zero
 * @param recentWorkouts      at most {@value GetClientProgressHandler#RECENT_WORKOUTS}, the latest first
 * @param suggestionsToReview the client's progression suggestions waiting for the coach
 */
public record ClientProgressView(UUID clientId, String clientEmail, Instant coachedSince, BodyWeight bodyWeight,
                                 int workoutsLast7Days, List<WeekVolume> weeklyVolume,
                                 List<Workout> recentWorkouts, int suggestionsToReview) {

    public record BodyWeight(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {
    }

    public record WeekVolume(LocalDate weekStart, int workouts, BigDecimal volumeKg) {
    }

    public record Workout(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg) {
    }
}
