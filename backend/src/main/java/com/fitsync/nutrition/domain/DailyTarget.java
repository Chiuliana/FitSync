package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A client's daily targets (FR-12, FR-13; specification, section 9: DailyTarget): calories, macronutrients and water,
 * with the choices and the body they were worked out from. One per client; setting it again replaces it.
 * <p>
 * The numbers are kept as they were worked out, with what they were based on (the weight, the goal, the formula), so
 * the client sees why the target is what it is. They change when the client sets the target again and when their
 * goal changes; following each new weigh-in automatically is a later step (see the README's future work).
 */
public final class DailyTarget extends AggregateRoot<ClientId> {

    private final BmrFormulaType formula;
    private final BigDecimal bodyFatPercent;
    private final Goal goal;
    private final BigDecimal weightKg;
    private final EnergyExpenditure energy;
    private final NutritionTarget target;
    private final int waterMl;
    private final Instant calculatedAt;

    private DailyTarget(ClientId owner, BmrFormulaType formula, BigDecimal bodyFatPercent, BigDecimal weightKg,
                        EnergyExpenditure energy, NutritionTarget target, int waterMl, Instant calculatedAt) {
        super(owner);
        this.formula = Objects.requireNonNull(formula, "formula must not be null");
        this.bodyFatPercent = bodyFatPercent;
        this.weightKg = Objects.requireNonNull(weightKg, "weightKg must not be null");
        this.energy = Objects.requireNonNull(energy, "energy must not be null");
        this.target = Objects.requireNonNull(target, "target must not be null");
        this.goal = target.goal();
        this.waterMl = waterMl;
        this.calculatedAt = Objects.requireNonNull(calculatedAt, "calculatedAt must not be null");
        if (energy.formula() != formula || target.formula() != formula) {
            throw new IllegalArgumentException("The target was not worked out with " + formula);
        }
        if (waterMl < WaterTarget.MIN_ML || waterMl > WaterTarget.MAX_ML) {
            throw new IllegalArgumentException("Water target out of range: " + waterMl);
        }
    }

    /** The target worked out now from the client's body and choices. */
    public static DailyTarget calculated(ClientId owner, BodyStats body, EnergyExpenditure energy,
                                         NutritionTarget target, Instant now) {
        return new DailyTarget(owner, energy.formula(), body.bodyFatPercent().orElse(null), body.weightKg(), energy,
                target, WaterTarget.forWeight(body.weightKg()), now);
    }

    public static DailyTarget reconstitute(ClientId owner, BmrFormulaType formula, BigDecimal bodyFatPercent,
                                           BigDecimal weightKg, EnergyExpenditure energy, NutritionTarget target,
                                           int waterMl, Instant calculatedAt) {
        return new DailyTarget(owner, formula, bodyFatPercent, weightKg, energy, target, waterMl, calculatedAt);
    }

    public ClientId ownerId() {
        return id();
    }

    public BmrFormulaType formula() {
        return formula;
    }

    public Optional<BigDecimal> bodyFatPercent() {
        return Optional.ofNullable(bodyFatPercent);
    }

    public Goal goal() {
        return goal;
    }

    /** The weight the target was worked out from. */
    public BigDecimal weightKg() {
        return weightKg;
    }

    public EnergyExpenditure energy() {
        return energy;
    }

    /** Calories and macronutrients. */
    public NutritionTarget target() {
        return target;
    }

    public int waterMl() {
        return waterMl;
    }

    public Instant calculatedAt() {
        return calculatedAt;
    }

    /**
     * Whether a meal reached the calorie target: the day was below it before the meal, and is at the target or above
     * after it. Only the meal that crosses the line gives the event, so it happens at most once a day without
     * remembering anything; the meals after it start above the line. Calories are compared in whole kcal, rounded
     * like the day summary ({@link #wholeKcal}), so "0 kcal left" and "target reached" always agree.
     */
    public Optional<DailyTargetReached> reachedBy(LogDate date, BigDecimal kcalBefore, BigDecimal kcalAfter,
                                                  Instant now) {
        int before = wholeKcal(kcalBefore);
        int after = wholeKcal(kcalAfter);
        int goal = target.kcal();
        return before < goal && after >= goal
                ? Optional.of(new DailyTargetReached(ownerId(), date, goal, after, now))
                : Optional.empty();
    }

    /** Calories as the client sees them: whole kcal, half up. */
    public static int wholeKcal(BigDecimal kcal) {
        return kcal.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
