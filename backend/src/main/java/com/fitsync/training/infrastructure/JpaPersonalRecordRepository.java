package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.PersonalRecord;
import com.fitsync.training.domain.PersonalRecordId;
import com.fitsync.training.domain.PersonalRecordRepository;
import com.fitsync.training.domain.RecordKind;
import com.fitsync.training.domain.RecordValue;
import com.fitsync.training.domain.WorkoutSessionId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link PersonalRecordRepository} port with JPA and PostgreSQL (FR-08). */
@Component
class JpaPersonalRecordRepository implements PersonalRecordRepository {

    private final PersonalRecordJpaRepository jpa;

    JpaPersonalRecordRepository(PersonalRecordJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PersonalRecord> findById(PersonalRecordId id) {
        return jpa.findById(new PersonalRecordJpaEntity.Key(id.clientId().value(), id.exerciseId().value(),
                id.kind().name())).map(JpaPersonalRecordRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonalRecord> findByClient(ClientId client) {
        return jpa.findByClientId(client.value()).stream().map(JpaPersonalRecordRepository::toDomain).toList();
    }

    @Override
    @Transactional
    public void save(PersonalRecord record) {
        var id = record.id();
        jpa.save(new PersonalRecordJpaEntity(id.clientId().value(), id.exerciseId().value(), id.kind().name(),
                record.value().kg(), record.sessionId().value(), record.achievedAt()));
    }

    private static PersonalRecord toDomain(PersonalRecordJpaEntity entity) {
        var id = new PersonalRecordId(new ClientId(entity.getClientId()), new ExerciseId(entity.getExerciseId()),
                RecordKind.valueOf(entity.getKind()));
        return PersonalRecord.reconstitute(id, new RecordValue(entity.getValueKg()),
                new WorkoutSessionId(entity.getSessionId()), entity.getAchievedAt());
    }
}
