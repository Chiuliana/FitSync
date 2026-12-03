package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Reads the client's daily targets (FR-12, FR-13); only their own (NFR-02). */
public final class GetDailyTargetHandler {

    private final DailyTargetRepository targets;

    public GetDailyTargetHandler(DailyTargetRepository targets) {
        this.targets = targets;
    }

    public Result<DailyTargetView> handle(UUID clientId) {
        return targets.findByOwner(new ClientId(clientId))
                .map(target -> Result.success(DailyTargetView.of(target)))
                .orElseGet(() -> Result.failure(NutritionErrors.TARGET_NOT_SET));
    }
}
