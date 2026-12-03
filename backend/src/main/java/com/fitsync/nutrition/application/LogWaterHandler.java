package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryId;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;

/** Logs a drink of water (FR-13). */
public final class LogWaterHandler implements CommandHandler<LogWaterCommand, Result<WaterView>> {

    private final WaterEntryRepository water;
    private final Clock clock;

    public LogWaterHandler(WaterEntryRepository water, Clock clock) {
        this.water = water;
        this.clock = clock;
    }

    @Override
    public Class<LogWaterCommand> commandType() {
        return LogWaterCommand.class;
    }

    @Override
    public Result<WaterView> handle(LogWaterCommand command) {
        var entry = LogDate.parse(command.date(), LocalDate.now(clock))
                .flatMap(date -> WaterEntry.log(WaterEntryId.newId(), new ClientId(command.clientId()), date,
                        command.ml(), clock.instant()));
        if (entry instanceof Result.Success<WaterEntry>(var logged)) {
            water.add(logged);
        }
        return entry.map(WaterView::of);
    }
}
