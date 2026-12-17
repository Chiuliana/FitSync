package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import java.util.UUID;

/** This person is no longer a coach, so they coach nobody (FR-29); the answer is how many links were closed. */
public record LeaveCoachingCommand(UUID coachId) implements Command<Integer> {
}
