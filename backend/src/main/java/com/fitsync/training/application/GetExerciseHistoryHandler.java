package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseHistory;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.PersonalRecordRepository;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * Reads the client's history and record on one exercise (FR-08). Only the client's own workouts are read (NFR-02):
 * the client comes from the token, never from the request.
 */
public final class GetExerciseHistoryHandler {

    /** How many completed workouts the history screen shows; enough for a few months of training. */
    public static final int MAX_WORKOUTS = 20;

    private final WorkoutSessionRepository sessions;
    private final PersonalRecordRepository records;
    private final ExerciseRepository exercises;

    public GetExerciseHistoryHandler(WorkoutSessionRepository sessions, PersonalRecordRepository records,
                                     ExerciseRepository exercises) {
        this.sessions = sessions;
        this.records = records;
        this.exercises = exercises;
    }

    public Result<ExerciseHistoryView> handle(GetExerciseHistoryQuery query) {
        if (query.exerciseId() == null || exercises.findById(new ExerciseId(query.exerciseId())).isEmpty()) {
            return Result.failure(TrainingErrors.EXERCISE_NOT_FOUND);
        }
        var client = new ClientId(query.clientId());
        var exercise = new ExerciseId(query.exerciseId());
        var history = ExerciseHistory.of(exercise, sessions.findCompletedWithExercise(client, exercise, MAX_WORKOUTS));
        return Result.success(ExerciseHistoryView.of(history,
                records.findById(new PersonalRecordId(client, exercise, RecordKind.MAX_WEIGHT)),
                records.findById(new PersonalRecordId(client, exercise, RecordKind.ESTIMATED_1RM)),
                records.findById(new PersonalRecordId(client, exercise, RecordKind.VOLUME))));
    }
}
