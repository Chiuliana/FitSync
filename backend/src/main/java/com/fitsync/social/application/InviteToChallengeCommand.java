package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The creator of a challenge invites one of their friends (FR-22). */
public record InviteToChallengeCommand(UUID userId, UUID challengeId, UUID friendId)
        implements Command<Result<ChallengeView>> {
}
