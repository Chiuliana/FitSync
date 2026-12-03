package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;

/**
 * <b>Strategy pattern, a ConcreteStrategy</b>: the Mifflin-St Jeor equation (Mifflin et al., 1990), the most accurate
 * for most adults and FitSync's default (FR-12).
 * <pre>
 * BMR = 10 × kg + 6.25 × cm − 5 × age + 5     (men)
 * BMR = 10 × kg + 6.25 × cm − 5 × age − 161   (women)
 * </pre>
 */
public final class MifflinStJeor implements BmrFormula {

    private static final BigDecimal PER_KG = new BigDecimal("10");
    private static final BigDecimal PER_CM = new BigDecimal("6.25");
    private static final BigDecimal PER_YEAR = new BigDecimal("5");
    private static final BigDecimal MEN = new BigDecimal("5");
    private static final BigDecimal WOMEN = new BigDecimal("-161");

    @Override
    public BmrFormulaType type() {
        return BmrFormulaType.MIFFLIN_ST_JEOR;
    }

    @Override
    public Result<BigDecimal> bmr(BodyStats body) {
        return Result.success(PER_KG.multiply(body.weightKg())
                .add(PER_CM.multiply(BigDecimal.valueOf(body.heightCm())))
                .subtract(PER_YEAR.multiply(BigDecimal.valueOf(body.ageYears())))
                .add(body.sex() == Sex.MALE ? MEN : WOMEN));
    }
}
