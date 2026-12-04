package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** An invited client joins a challenge (FR-22). */
public record JoinChallengeCommand(UUID userId, UUID challengeId) implements Command<Result<ChallengeView>> {
}
