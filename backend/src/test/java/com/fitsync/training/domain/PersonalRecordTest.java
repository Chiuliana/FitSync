package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-08: a maximum-weight record is beaten only by a strictly heavier weight, and that records an event. */
class PersonalRecordTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final Instant FIRST_DAY = Instant.parse("2026-11-30T18:00:00Z");
    private static final Instant LATER = FIRST_DAY.plusSeconds(3 * 24 * 3600);

    private final WorkoutSessionId firstWorkout = WorkoutSessionId.newId();
    private final WorkoutSessionId laterWorkout = WorkoutSessionId.newId();

    private PersonalRecord startAtHundred() {
        return PersonalRecord.first(new PersonalRecordId(CLIENT, SQUAT, RecordKind.MAX_WEIGHT), RecordValue.of("100"), firstWorkout, FIRST_DAY);
    }

    @Test
    void theFirstRecordIsAStartingPointWithoutAnEvent() {
        var record = startAtHundred();

        assertThat(record.id()).isEqualTo(new PersonalRecordId(CLIENT, SQUAT, RecordKind.MAX_WEIGHT));
        assertThat(record.value()).isEqualTo(RecordValue.of("100"));
        assertThat(record.sessionId()).isEqualTo(firstWorkout);
        assertThat(record.pullDomainEvents()).isEmpty();
    }

    @Test
    void aHeavierWeightBeatsTheRecordAndRecordsTheEvent() {
        var record = startAtHundred();

        assertThat(record.tryToBeat(RecordValue.of("102.5"), laterWorkout, LATER)).isTrue();

        assertThat(record.value()).isEqualTo(RecordValue.of("102.5"));
        assertThat(record.sessionId()).isEqualTo(laterWorkout);
        assertThat(record.achievedAt()).isEqualTo(LATER);
        assertThat(record.pullDomainEvents()).containsExactly(new PersonalRecordAchieved(CLIENT, SQUAT,
                RecordKind.MAX_WEIGHT, RecordValue.of("100"), RecordValue.of("102.5"), laterWorkout, LATER));
    }

    @Test
    void theSameOrALighterWeightLeavesTheRecordAsItIs() {
        var record = startAtHundred();

        assertThat(record.tryToBeat(RecordValue.of("100"), laterWorkout, LATER)).isFalse();
        assertThat(record.tryToBeat(RecordValue.of("95"), laterWorkout, LATER)).isFalse();

        assertThat(record.value()).isEqualTo(RecordValue.of("100"));
        assertThat(record.sessionId()).isEqualTo(firstWorkout);
        assertThat(record.achievedAt()).isEqualTo(FIRST_DAY);
        assertThat(record.pullDomainEvents()).isEmpty();
    }
}
