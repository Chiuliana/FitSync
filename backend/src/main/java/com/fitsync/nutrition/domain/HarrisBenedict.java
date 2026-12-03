package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;

/**
 * <b>Strategy pattern, a ConcreteStrategy</b>: the Harris-Benedict equation as revised by Roza and Shizgal (1984),
 * the classic formula many coaches and apps still use (FR-12). It gives a little more than Mifflin-St Jeor for most
 * people.
 * <pre>
 * BMR =  88.362 + 13.397 × kg + 4.799 × cm − 5.677 × age   (men)
 * BMR = 447.593 +  9.247 × kg + 3.098 × cm − 4.330 × age   (women)
 * </pre>
 */
public final class HarrisBenedict implements BmrFormula {

    /** The four numbers of one sex's equation. */
    private record Coefficients(BigDecimal base, BigDecimal perKg, BigDecimal perCm, BigDecimal perYear) {

        Coefficients(String base, String perKg, String perCm, String perYear) {
            this(new BigDecimal(base), new BigDecimal(perKg), new BigDecimal(perCm), new BigDecimal(perYear));
        }
    }

    private static final Coefficients MEN = new Coefficients("88.362", "13.397", "4.799", "5.677");
    private static final Coefficients WOMEN = new Coefficients("447.593", "9.247", "3.098", "4.330");

    @Override
    public BmrFormulaType type() {
        return BmrFormulaType.HARRIS_BENEDICT;
    }

    @Override
    public Result<BigDecimal> bmr(BodyStats body) {
        var c = body.sex() == Sex.MALE ? MEN : WOMEN;
        return Result.success(c.base()
                .add(c.perKg().multiply(body.weightKg()))
                .add(c.perCm().multiply(BigDecimal.valueOf(body.heightCm())))
                .subtract(c.perYear().multiply(BigDecimal.valueOf(body.ageYears()))));
    }
}
