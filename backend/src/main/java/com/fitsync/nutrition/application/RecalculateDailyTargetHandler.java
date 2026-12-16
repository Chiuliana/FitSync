package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.sharedkernel.CommandHandler;

/**
 * FR-12: works out a client's target again with the formula and the body fat they chose, the current profile and the
 * current weight. A client who never set a target still has none: setting the first one is their decision.
 */
public final class RecalculateDailyTargetHandler implements CommandHandler<RecalculateDailyTargetCommand, Boolean> {

    private final DailyTargetRepository targets;
    private final SetDailyTargetHandler setTarget;

    public RecalculateDailyTargetHandler(DailyTargetRepository targets, SetDailyTargetHandler setTarget) {
        this.targets = targets;
        this.setTarget = setTarget;
    }

    @Override
    public Class<RecalculateDailyTargetCommand> commandType() {
        return RecalculateDailyTargetCommand.class;
    }

    @Override
    public Boolean handle(RecalculateDailyTargetCommand command) {
        return targets.findByOwner(new ClientId(command.clientId()))
                .map(current -> setTarget.handle(new SetDailyTargetCommand(command.clientId(),
                        current.formula().name(), current.bodyFatPercent().orElse(null))).isSuccess())
                .orElse(false);
    }
}
