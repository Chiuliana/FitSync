package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The invited client accepts or declines a coach's invitation. */
public record AnswerInvitationCommand(UUID clientId, UUID invitationId, boolean accept)
        implements Command<Result<CoachLinkView>> {
}
