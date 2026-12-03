package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.Set;

/**
 * The invited client accepts or declines. Only the invited client can answer: for anyone else the invitation does
 * not exist. A client has one coach at a time, so accepting while another coach is active is refused.
 */
public final class AnswerInvitationHandler implements CommandHandler<AnswerInvitationCommand, Result<CoachLinkView>> {

    private final CoachClientRepository links;
    private final UserDirectory users;
    private final Clock clock;

    public AnswerInvitationHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        this.links = links;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<AnswerInvitationCommand> commandType() {
        return AnswerInvitationCommand.class;
    }

    @Override
    public Result<CoachLinkView> handle(AnswerInvitationCommand command) {
        var client = new ClientId(command.clientId());
        var found = links.findById(new CoachClientId(command.invitationId()))
                .filter(link -> link.clientId().equals(client));
        if (found.isEmpty()) {
            return Result.failure(CoachingErrors.INVITATION_NOT_FOUND);
        }
        var link = found.get();
        Result<CoachClient> answered;
        if (command.accept()) {
            var coach = links.findActiveByClient(client);
            answered = coach.isPresent() && !coach.get().equals(link)
                    ? Result.failure(CoachingErrors.CLIENT_HAS_COACH)
                    : link.accept(clock.instant());
        } else {
            answered = link.decline(clock.instant());
        }
        return answered.map(saved -> {
            links.save(saved);
            return CoachLinkView.of(saved,
                    users.emailsOf(Set.of(saved.coachId().value(), saved.clientId().value())));
        });
    }
}
