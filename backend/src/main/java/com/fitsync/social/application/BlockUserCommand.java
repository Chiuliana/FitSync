package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-19: block another client; {@code block = false} lifts the block. */
public record BlockUserCommand(UUID userId, UUID otherId, boolean block) implements Command<Result<Boolean>> {
}
