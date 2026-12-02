package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;

/** A client has at most one record of each kind per exercise, so these three values identify it (FR-08). */
public record PersonalRecordId(ClientId clientId, ExerciseId exerciseId, RecordKind kind) implements ValueObject {

    public PersonalRecordId {
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
    }
}
