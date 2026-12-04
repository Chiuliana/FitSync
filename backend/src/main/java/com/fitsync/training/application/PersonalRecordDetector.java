package com.fitsync.training.application;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.training.domain.PersonalRecord;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.PersonalRecordRepository;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * <b>Observer pattern, a concrete observer</b>: when a workout is completed, checks every trained exercise for a new
 * record of each {@link RecordKind}: maximum weight, estimated 1RM and volume (FR-08; specification, section 8,
 * pattern 11).
 * <p>
 * The {@code WorkoutSession} that records {@link WorkoutCompleted} does not know this class: the dispatcher finds it
 * because it is a {@link DomainEventHandler} bean. Records could have been checked inside
 * {@code CompleteWorkoutHandler}, but then every new reaction to a completed workout (progression, challenges,
 * notifications) would mean changing that handler; with observers, each reaction is a class of its own.
 * <p>
 * It runs inside the transaction of the completion, so the workout and its records are saved together or not at all.
 * A beaten record is published as {@code PersonalRecordAchieved}, for Notification (FR-24) to observe.
 */
public final class PersonalRecordDetector implements DomainEventHandler<WorkoutCompleted> {

    private final WorkoutSessionRepository sessions;
    private final PersonalRecordRepository records;
    private final DomainEventDispatcher events;

    public PersonalRecordDetector(WorkoutSessionRepository sessions, PersonalRecordRepository records,
                                  DomainEventDispatcher events) {
        this.sessions = sessions;
        this.records = records;
        this.events = events;
    }

    @Override
    public Class<WorkoutCompleted> eventType() {
        return WorkoutCompleted.class;
    }

    @Override
    public void handle(WorkoutCompleted event) {
        // The event carries ids only; the sets are read from the session, which the completion has just saved.
        var session = sessions.findById(event.sessionId()).orElseThrow(
                () -> new IllegalStateException("The completed session " + event.sessionId() + " is not saved"));
        for (var exercise : event.exercises()) {
            var workingSets = session.workingSets(exercise);
            for (var kind : RecordKind.values()) {
                kind.measure(workingSets).ifPresent(value -> keepBest(
                        new PersonalRecordId(event.clientId(), exercise, kind), value, event));
            }
        }
    }

    private void keepBest(PersonalRecordId id, RecordValue value, WorkoutCompleted event) {
        records.findById(id).ifPresentOrElse(
                record -> {
                    if (record.tryToBeat(value, event.sessionId(), event.occurredOn())) {
                        records.save(record);
                        events.dispatchAll(record.pullDomainEvents());
                    }
                },
                () -> records.save(PersonalRecord.first(id, value, event.sessionId(), event.occurredOn())));
    }
}
