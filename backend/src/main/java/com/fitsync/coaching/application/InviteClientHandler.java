package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.Set;

/**
 * A coach invites a client by email (decision of week 5: invite and accept). The client is found through Identity's
 * contract; a coach cannot invite the same client twice while an invitation waits or the client is already theirs.
 */
public final class InviteClientHandler implements CommandHandler<InviteClientCommand, Result<CoachLinkView>> {

    private final CoachClientRepository links;
    private final UserDirectory users;
    private final Clock clock;

    public InviteClientHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        this.links = links;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<InviteClientCommand> commandType() {
        return InviteClientCommand.class;
    }

    @Override
    public Result<CoachLinkView> handle(InviteClientCommand command) {
        var coach = new CoachId(command.coachId());
        var client = users.findClientByEmail(command.email());
        if (client.isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_FOUND);
        }
        if (links.findLive(coach, client.get()).isPresent()) {
            return Result.failure(CoachingErrors.ALREADY_LINKED);
        }
        var link = CoachClient.invite(CoachClientId.newId(), coach, client.get(), clock.instant());
        links.save(link);
        return Result.success(CoachLinkView.of(link, users.emailsOf(Set.of(coach.value(), client.get().value()))));
    }
}
