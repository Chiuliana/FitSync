package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The creator calls a challenge off before it starts (FR-22). */
public record CancelChallengeCommand(UUID userId, UUID challengeId) implements Command<Result<ChallengeView>> {
}
