package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.Set;

/**
 * Either side ends the coaching (FR-17); for anyone else the link does not exist. At once, the coach can no longer see
 * the client's progress, review their suggestions, comment or assign plans, because each of those asks for an active
 * link. The plan already assigned stays: the copy is the client's, who may go on with it until another one replaces it.
 */
public final class EndCoachLinkHandler implements CommandHandler<EndCoachLinkCommand, Result<CoachLinkView>> {

    private final CoachClientRepository links;
    private final UserDirectory users;
    private final Clock clock;

    public EndCoachLinkHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        this.links = links;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<EndCoachLinkCommand> commandType() {
        return EndCoachLinkCommand.class;
    }

    @Override
    public Result<CoachLinkView> handle(EndCoachLinkCommand command) {
        var link = links.findById(new CoachClientId(command.linkId()))
                .filter(found -> found.involves(command.userId()));
        if (link.isEmpty()) {
            return Result.failure(CoachingErrors.LINK_NOT_FOUND);
        }
        return link.get().end(clock.instant()).map(ended -> {
            links.save(ended);
            return CoachLinkView.of(ended, users.emailsOf(Set.of(ended.coachId().value(), ended.clientId().value())));
        });
    }
}
