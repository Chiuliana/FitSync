package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryId;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link WaterEntryRepository} port with JPA and PostgreSQL (FR-13). */
@Component
class JpaWaterEntryRepository implements WaterEntryRepository {

    private final WaterEntryJpaRepository jpa;

    JpaWaterEntryRepository(WaterEntryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void add(WaterEntry entry) {
        jpa.save(new WaterEntryJpaEntity(entry.id().value(), entry.ownerId().value(), entry.date().value(),
                entry.ml(), entry.loggedAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaterEntry> findByOwnerAndDate(ClientId owner, LogDate date) {
        return jpa.findByOwnerIdAndLogDateOrderByLoggedAtAsc(owner.value(), date.value()).stream()
                .map(JpaWaterEntryRepository::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaterEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to) {
        return jpa.findByOwnerIdAndLogDateBetweenOrderByLoggedAtAsc(owner.value(), from.value(), to.value()).stream()
                .map(JpaWaterEntryRepository::toDomain)
                .toList();
    }

    private static WaterEntry toDomain(WaterEntryJpaEntity row) {
        return WaterEntry.reconstitute(new WaterEntryId(row.getId()), new ClientId(row.getOwnerId()),
                new LogDate(row.getLogDate()), row.getMl(), row.getLoggedAt());
    }
}
