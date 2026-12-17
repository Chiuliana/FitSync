package com.fitsync.training.domain;

/**
 * Command pattern: what a {@link LogCommand} needs from the session it acts on, the exercise whose sets it changes.
 * <p>
 * It is package-private on purpose. Commands are public, because the database adapter saves and rebuilds them, but
 * nobody outside this package can get an object of this type, so nobody but {@link CommandHistory} can run a command.
 * A command run on the side would change the sets without the history knowing, and the next undo would go wrong.
 */
@FunctionalInterface
interface ExercisesToChange {

    SessionExercise exercise(SessionExerciseId id);
}
