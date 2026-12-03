package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The addressee of a friend request answers it (FR-19). {@code answer}: {@code ACCEPT} or {@code REJECT}. */
public record AnswerFriendRequestCommand(UUID userId, UUID friendshipId, String answer)
        implements Command<Result<FriendshipView>> {
}
