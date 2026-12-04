package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import java.time.Instant;
import java.util.UUID;

/**
 * A client completed a workout at {@code completedAt}: count it in their active challenges (FR-22). Sent by Social's
 * listener of Training's public {@code WorkoutCompleted} event.
 *
 * @return how many challenges it counted in
 */
public record RecordChallengeWorkoutCommand(UUID userId, Instant completedAt) implements Command<Integer> {
}
