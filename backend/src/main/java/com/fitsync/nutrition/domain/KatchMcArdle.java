package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;

/**
 * <b>Strategy pattern, a ConcreteStrategy</b>: the Katch-McArdle equation (FR-12). It works from lean body mass, the
 * weight of everything but fat, so it ignores sex, age and height: two people of the same weight get different
 * results when one carries more muscle. The best choice for lean, muscular clients, if their body fat is known.
 * <pre>
 * lean mass = kg × (1 − body fat % / 100)
 * BMR       = 370 + 21.6 × lean mass
 * </pre>
 * Without a body-fat measurement it cannot be used; it says so instead of guessing.
 */
public final class KatchMcArdle implements BmrFormula {

    private static final BigDecimal BASE = new BigDecimal("370");
    private static final BigDecimal PER_LEAN_KG = new BigDecimal("21.6");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    @Override
    public BmrFormulaType type() {
        return BmrFormulaType.KATCH_MCARDLE;
    }

    @Override
    public Result<BigDecimal> bmr(BodyStats body) {
        return body.bodyFatPercent()
                .map(percent -> {
                    var leanShare = BigDecimal.ONE.subtract(percent.divide(HUNDRED));
                    var leanKg = body.weightKg().multiply(leanShare);
                    return Result.success(BASE.add(PER_LEAN_KG.multiply(leanKg)));
                })
                .orElseGet(() -> Result.failure(NutritionErrors.BODY_FAT_REQUIRED));
    }
}
