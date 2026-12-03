package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** A coach invites a client, by the email the client registered with. */
public record InviteClientCommand(UUID coachId, String email) implements Command<Result<CoachLinkView>> {
}
