package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;

/**
 * <b>Strategy pattern</b>: one way of estimating the basal metabolic rate (BMR), the energy a body burns in a day at
 * complete rest (FR-12; specification, section 8, pattern 10: {@code BmrFormula}).
 * <p>
 * <b>The problem.</b> There is no single right formula. Mifflin-St Jeor is the most accurate for most people;
 * Harris-Benedict is the classic many apps and coaches still use; Katch-McArdle is better for lean, muscular people,
 * because it works from lean body mass instead of total weight. The client (or their coach) chooses. Written as a
 * {@code switch}, the choice would be repeated wherever the BMR is needed, and each new formula would change that code.
 * <p>
 * <b>The solution.</b> Each formula is a class behind this interface. The code that needs a BMR,
 * {@link EnergyExpenditure}, receives a formula and calls it, without knowing which one it is. A new formula is a new
 * class, and nothing else changes.
 * <p>
 * <b>Roles:</b> Strategy = this interface; ConcreteStrategy = {@link MifflinStJeor}, {@link HarrisBenedict},
 * {@link KatchMcArdle}; Context = {@link EnergyExpenditure}. The choice is stored by name ({@link BmrFormulaType}).
 */
public interface BmrFormula {

    /** Which formula this is; stored with the client's target (specification, section 9: DailyTarget.Formula). */
    BmrFormulaType type();

    /**
     * The BMR in kcal per day, unrounded, or why this formula cannot be used for this body (Katch-McArdle without a
     * body-fat measurement).
     */
    Result<BigDecimal> bmr(BodyStats body);
}
