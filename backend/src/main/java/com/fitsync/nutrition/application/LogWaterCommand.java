package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.UUID;

/** Use case FR-13: a client logs a drink of water on one of their days ({@code clientId} from the token, NFR-02). */
public record LogWaterCommand(UUID clientId, LocalDate date, Integer ml) implements Command<Result<WaterView>> {
}
