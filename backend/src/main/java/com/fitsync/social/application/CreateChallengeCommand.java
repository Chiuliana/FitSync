package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.UUID;

/** A client sets up a challenge: {@code workouts} workouts in {@code days} days from {@code startDate} (FR-22). */
public record CreateChallengeCommand(UUID userId, int workouts, int days, LocalDate startDate)
        implements Command<Result<ChallengeView>> {
}
