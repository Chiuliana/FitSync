package com.fitsync.training.domain;

/**
 * <b>Abstract Factory pattern</b>, Training's half: creates the progression strategies that suit the client's goal
 * (FR-09; specification, section 7: "the goal chooses the default strategy", and section 8, pattern 4).
 * <p>
 * <b>The problem.</b> A goal asks for a consistent family of choices. Eating in a deficit (cut), recovery varies from
 * day to day, so heavy lifts should be steered by effort; in a surplus (bulk) the load can go up after every success.
 * The strategy for compound and for isolation exercises must come from the <i>same</i> goal: chosen one by one, a
 * cut's compound strategy could end up next to a bulk's isolation strategy, and nothing would notice.
 * <p>
 * <b>The solution.</b> One factory per goal creates the whole family, and the code that needs a strategy receives a
 * factory: it can only get matching products. A new goal is a new factory, and no caller changes.
 * <p>
 * <b>What varies.</b> The compound strategy is different under every goal. Isolation lifts progress by double
 * progression under all of them, as the specification's table says: small muscles cannot take a bigger step in a bulk
 * either. The family still names both products, so a goal can change either one in a single place.
 * <p>
 * <b>Two halves of one family.</b> The specification's family is "calorie target + progression strategy", across
 * Nutrition and Training. Modules may not share classes, so each module has its half: Nutrition's
 * {@code GoalProfileFactory} creates the calorie adjustment and the macro split, this one the progression strategies.
 * Both read the same goal from {@code identity.contracts}, and Nutrition works its stored target out again
 * when the goal changes, so the halves keep matching; {@code GoalFamiliesTests} fails the build when a goal is
 * missing from one of them.
 * <p>
 * <b>Roles:</b> AbstractFactory = this interface; ConcreteFactory = {@link CutProfileFactory},
 * {@link BulkProfileFactory}, {@link MaintainProfileFactory}; AbstractProduct = {@link ProgressionStrategy};
 * ConcreteProducts = {@link LinearProgression}, {@link DoubleProgression}, {@link RpeBasedProgression}; Client =
 * {@code ProgressionSuggestionHandler}.
 */
public interface GoalProfileFactory {

    /** The goal whose family this factory creates. */
    Goal goal();

    /** The strategy for multi-joint lifts (squat, bench press, deadlift ...). */
    ProgressionStrategy compoundStrategy();

    /** The strategy for single-joint lifts (curl, cable fly, leg extension ...). */
    ProgressionStrategy isolationStrategy();

    /** The product of this family for the exercise's type. */
    default ProgressionStrategy strategyFor(Exercise exercise) {
        return switch (exercise.type()) {
            case COMPOUND -> compoundStrategy();
            case ISOLATION -> isolationStrategy();
        };
    }
}
