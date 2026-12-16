package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import java.util.UUID;

/** FR-12: the client's goal changed, so their daily target is worked out again. Returns whether it was replaced. */
public record RecalculateDailyTargetCommand(UUID clientId) implements Command<Boolean> {
}
