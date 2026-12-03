package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;

/**
 * A drink of water: how many millilitres, on which of the client's days, and when it was logged (FR-13;
 * specification, section 9: WaterEntry). The daily target is FR-13's second half, with the calorie target (step 9).
 */
public final class WaterEntry extends AggregateRoot<WaterEntryId> {

    /** One entry is one drink: a large bottle fits, a typing mistake such as 25000 does not. */
    public static final int MAX_ML = 3000;

    private final ClientId ownerId;
    private final LogDate date;
    private final int ml;
    private final Instant loggedAt;

    private WaterEntry(WaterEntryId id, ClientId ownerId, LogDate date, int ml, Instant loggedAt) {
        super(id);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.loggedAt = Objects.requireNonNull(loggedAt, "loggedAt must not be null");
        if (!isValid(ml)) {
            throw new IllegalArgumentException("Water must be 1 to " + MAX_ML + " ml: " + ml);
        }
        this.ml = ml;
    }

    /** A drink typed by a client: an error instead of an exception when the amount is missing or out of range. */
    public static Result<WaterEntry> log(WaterEntryId id, ClientId owner, LogDate date, Integer ml, Instant loggedAt) {
        if (ml == null || !isValid(ml)) {
            return Result.failure(NutritionErrors.WATER_ML_INVALID);
        }
        return Result.success(new WaterEntry(id, owner, date, ml, loggedAt));
    }

    public static WaterEntry reconstitute(WaterEntryId id, ClientId owner, LogDate date, int ml, Instant loggedAt) {
        return new WaterEntry(id, owner, date, ml, loggedAt);
    }

    private static boolean isValid(int ml) {
        return ml >= 1 && ml <= MAX_ML;
    }

    public ClientId ownerId() {
        return ownerId;
    }

    public LogDate date() {
        return date;
    }

    public int ml() {
        return ml;
    }

    public Instant loggedAt() {
        return loggedAt;
    }
}
