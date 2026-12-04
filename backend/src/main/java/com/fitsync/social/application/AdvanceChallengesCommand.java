package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;

/** Moves every challenge whose date has come to its next stage (FR-22). Sent by the scheduled job. */
public record AdvanceChallengesCommand() implements Command<AdvanceChallengesCommand.Outcome> {

    /** What the run did, for the log and the tests. */
    public record Outcome(int started, int cancelled, int finished) {
    }
}
