package com.fitsync.social.infrastructure;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.social.application.AdvanceChallengesCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The job that starts and finishes challenges by date (FR-22; specification, section 5: Spring {@code @Scheduled}).
 * It runs every hour, at minute 5 by default ({@code fitsync.challenges.schedule}), so a challenge moves on soon after
 * midnight and a missed run is caught up by the next one. It only sends a command: the rules are in the domain.
 */
@Component
class ChallengeScheduler {

    private static final Logger log = LoggerFactory.getLogger(ChallengeScheduler.class);

    private final CommandDispatcher commands;

    ChallengeScheduler(CommandDispatcher commands) {
        this.commands = commands;
    }

    @Scheduled(cron = "${fitsync.challenges.schedule:0 5 * * * *}")
    void advanceChallenges() {
        var outcome = commands.dispatch(new AdvanceChallengesCommand());
        log.info("Challenges advanced: {} started, {} cancelled, {} finished",
                outcome.started(), outcome.cancelled(), outcome.finished());
    }
}
