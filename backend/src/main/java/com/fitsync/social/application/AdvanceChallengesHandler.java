package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.ChallengeStatus;
import java.time.Clock;
import java.time.LocalDate;

/**
 * FR-22, automatic completion: on each run, challenges whose start date has come start (or are called off when too
 * few people joined), and active challenges whose end date has passed finish. "Today" comes from the {@link Clock},
 * so a test can choose the day. The rules stay in the challenge's states: this handler only asks each challenge to
 * start or finish, and publishes the events it records ({@code ChallengeStarted}, {@code ChallengeFinished}).
 */
public final class AdvanceChallengesHandler
        implements CommandHandler<AdvanceChallengesCommand, AdvanceChallengesCommand.Outcome> {

    private final ChallengeRepository challenges;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public AdvanceChallengesHandler(ChallengeRepository challenges, DomainEventDispatcher events, Clock clock) {
        this.challenges = challenges;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<AdvanceChallengesCommand> commandType() {
        return AdvanceChallengesCommand.class;
    }

    @Override
    public AdvanceChallengesCommand.Outcome handle(AdvanceChallengesCommand command) {
        var today = LocalDate.now(clock);
        var now = clock.instant();
        int started = 0;
        int cancelled = 0;
        int finished = 0;
        for (Challenge challenge : challenges.findDueToStart(today)) {
            if (challenge.start(today, now).isSuccess()) {
                save(challenge);
                if (challenge.status() == ChallengeStatus.ACTIVE) {
                    started++;
                } else {
                    cancelled++;
                }
            }
        }
        for (Challenge challenge : challenges.findActive()) {
            if (challenge.finish(today, now).isSuccess()) {                 // too early: its state says no
                save(challenge);
                finished++;
            }
        }
        return new AdvanceChallengesCommand.Outcome(started, cancelled, finished);
    }

    private void save(Challenge challenge) {
        challenges.save(challenge);
        events.dispatchAll(challenge.pullDomainEvents());
    }
}
