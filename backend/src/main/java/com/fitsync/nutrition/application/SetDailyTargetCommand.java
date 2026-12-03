package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case FR-12, FR-13: a client sets their daily targets. {@code clientId} comes from the access token (NFR-02).
 *
 * @param formula        {@code MIFFLIN_ST_JEOR} (when left out), {@code HARRIS_BENEDICT} or {@code KATCH_MCARDLE}
 * @param bodyFatPercent optional; needed only by Katch-McArdle
 */
public record SetDailyTargetCommand(UUID clientId, String formula, BigDecimal bodyFatPercent)
        implements Command<Result<DailyTargetView>> {
}
