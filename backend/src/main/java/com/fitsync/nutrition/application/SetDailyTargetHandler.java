package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.BmrFormulaType;
import com.fitsync.nutrition.domain.BodyStats;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.ClientProfiles;
import com.fitsync.nutrition.domain.ClientWeights;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.EnergyExpenditure;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.NutritionTarget;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Works out and saves a client's daily targets (FR-12, FR-13). Every pattern of the week meets here:
 * <ol>
 *   <li>the profile (Identity) and the weight (Body Metrics) arrive through Nutrition's own ports, never the other
 *   modules' classes;</li>
 *   <li>the chosen {@code BmrFormula} gives the BMR and the TDEE (<b>Strategy</b>, pattern 10);</li>
 *   <li>the goal's {@code GoalProfileFactory} adjusts and splits the calories (<b>Abstract Factory</b>, pattern 4);</li>
 *   <li>the weight gives the water target.</li>
 * </ol>
 */
public final class SetDailyTargetHandler implements CommandHandler<SetDailyTargetCommand, Result<DailyTargetView>> {

    private final DailyTargetRepository targets;
    private final ClientProfiles profiles;
    private final ClientWeights weights;
    private final Clock clock;

    public SetDailyTargetHandler(DailyTargetRepository targets, ClientProfiles profiles, ClientWeights weights,
                                 Clock clock) {
        this.targets = targets;
        this.profiles = profiles;
        this.weights = weights;
        this.clock = clock;
    }

    @Override
    public Class<SetDailyTargetCommand> commandType() {
        return SetDailyTargetCommand.class;
    }

    @Override
    public Result<DailyTargetView> handle(SetDailyTargetCommand command) {
        var owner = new ClientId(command.clientId());
        var formula = command.formula() == null
                ? Result.success(BmrFormulaType.DEFAULT)
                : BmrFormulaType.parse(command.formula());
        var bodyFat = BodyStats.parseBodyFat(command.bodyFatPercent());
        var choiceError = Result.firstFailure(formula, bodyFat);
        if (choiceError.isPresent()) {
            return Result.failure(choiceError.get());
        }
        var profile = profiles.find(owner);
        if (profile.isEmpty()) {
            return Result.failure(NutritionErrors.PROFILE_MISSING);
        }
        var weightKg = weights.currentKg(owner);
        if (weightKg.isEmpty()) {
            return Result.failure(NutritionErrors.WEIGHT_MISSING);
        }

        var client = profile.get();
        var body = new BodyStats(client.sex(), client.ageOn(LocalDate.now(clock)), client.heightCm(), weightKg.get(),
                bodyFat.orElseThrow());
        return EnergyExpenditure.of(formula.orElseThrow().formula(), body, client.activityLevel()).map(energy -> {
            var target = NutritionTarget.calculate(energy, body.weightKg(), client.goal().factory());
            var daily = DailyTarget.calculated(owner, body, energy, target, clock.instant());
            targets.save(daily);
            return DailyTargetView.of(daily);
        });
    }
}
