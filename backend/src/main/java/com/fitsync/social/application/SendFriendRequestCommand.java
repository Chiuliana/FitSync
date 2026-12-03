package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** A client asks the client registered with {@code email} to be friends (FR-19). */
public record SendFriendRequestCommand(UUID userId, String email) implements Command<Result<FriendshipView>> {
}
