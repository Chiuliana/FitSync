package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.PersonalRecord;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** The personal record adapter against a real PostgreSQL (FR-08). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaPersonalRecordRepositoryTest {

    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));
    private static final ExerciseId BENCH = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000002"));
    private static final Instant AT = Instant.parse("2026-12-02T18:00:00Z");

    @Autowired
    JpaPersonalRecordRepository records;

    @Autowired
    JpaWorkoutSessionRepository sessions;

    private final ClientId client = new ClientId(UUID.randomUUID());

    /** A record points to a real workout (foreign key), so the tests save one first. */
    private WorkoutSessionId savedWorkout() {
        var session = WorkoutSession.builder(client, AT.minusSeconds(3600)).completedAt(AT).build();
        sessions.save(session);
        return session.id();
    }

    @Test
    void savesARecordAndLoadsItBack() {
        var workout = savedWorkout();
        records.save(PersonalRecord.first(new PersonalRecordId(client, SQUAT, RecordKind.MAX_WEIGHT), RecordValue.of("102.5"), workout, AT));

        var loaded = records.findById(new PersonalRecordId(client, SQUAT, RecordKind.MAX_WEIGHT)).orElseThrow();

        assertThat(loaded.value()).isEqualTo(RecordValue.of("102.5"));
        assertThat(loaded.sessionId()).isEqualTo(workout);
        assertThat(loaded.achievedAt()).isEqualTo(AT);
    }

    @Test
    void savingABeatenRecordReplacesTheRow() {
        var first = savedWorkout();
        var second = savedWorkout();
        records.save(PersonalRecord.first(new PersonalRecordId(client, SQUAT, RecordKind.MAX_WEIGHT), RecordValue.of("100"), first, AT));
        var record = records.findById(new PersonalRecordId(client, SQUAT, RecordKind.MAX_WEIGHT)).orElseThrow();
        record.tryToBeat(RecordValue.of("105"), second, AT.plusSeconds(60));

        records.save(record);

        assertThat(records.findByClient(client)).singleElement().satisfies(saved -> {
            assertThat(saved.value()).isEqualTo(RecordValue.of("105"));
            assertThat(saved.sessionId()).isEqualTo(second);
        });
    }

    @Test
    void listsOnlyTheClientsOwnRecords() {
        var workout = savedWorkout();
        records.save(PersonalRecord.first(new PersonalRecordId(client, SQUAT, RecordKind.MAX_WEIGHT), RecordValue.of("100"), workout, AT));
        records.save(PersonalRecord.first(new PersonalRecordId(client, BENCH, RecordKind.MAX_WEIGHT), RecordValue.of("70"), workout, AT));

        assertThat(records.findByClient(client)).hasSize(2);
        assertThat(records.findByClient(new ClientId(UUID.randomUUID()))).isEmpty();
        assertThat(records.findById(new PersonalRecordId(new ClientId(UUID.randomUUID()), SQUAT,
                RecordKind.MAX_WEIGHT))).isEmpty();
    }
}
