package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.sharedkernel.CommandHandler;
import java.time.Clock;

/**
 * Closes every link of somebody who is no longer a coach (FR-29): the active ones end, so they no longer see what
 * clients share with their coach and the clients may choose another; the invitations that wait can no longer be
 * accepted. Clients keep the plans already assigned, as whenever the coaching ends.
 */
public final class LeaveCoachingHandler implements CommandHandler<LeaveCoachingCommand, Integer> {

    private final CoachClientRepository links;
    private final Clock clock;

    public LeaveCoachingHandler(CoachClientRepository links, Clock clock) {
        this.links = links;
        this.clock = clock;
    }

    @Override
    public Class<LeaveCoachingCommand> commandType() {
        return LeaveCoachingCommand.class;
    }

    @Override
    public Integer handle(LeaveCoachingCommand command) {
        int closed = 0;
        for (var link : links.findByCoach(new CoachId(command.coachId()))) {
            if (link.closeWithoutCoach(clock.instant())) {
                links.save(link);
                closed++;
            }
        }
        return closed;
    }
}
