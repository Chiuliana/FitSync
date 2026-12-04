package com.fitsync.training.infrastructure;

import com.fitsync.training.contracts.PersonalRecords;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.PersonalRecordRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Implements Training's public {@link PersonalRecords} contract over the record repository. */
@Component
class PersonalRecordsAdapter implements PersonalRecords {

    private final PersonalRecordRepository records;

    PersonalRecordsAdapter(PersonalRecordRepository records) {
        this.records = records;
    }

    @Override
    public Map<UUID, Integer> standingRecordsByWorkout(UUID clientId, Instant since) {
        return records.findByClient(new ClientId(clientId)).stream()
                .filter(record -> !record.achievedAt().isBefore(since))
                .collect(Collectors.groupingBy(record -> record.sessionId().value(),
                        Collectors.collectingAndThen(
                                Collectors.mapping(record -> record.id().exerciseId(), Collectors.toSet()),
                                exercises -> exercises.size())));
    }
}
