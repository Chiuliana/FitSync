package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The coach or the client ends their active link. */
public record EndCoachLinkCommand(UUID userId, UUID linkId) implements Command<Result<CoachLinkView>> {
}
