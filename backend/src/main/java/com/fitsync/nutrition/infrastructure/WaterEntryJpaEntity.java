package com.fitsync.nutrition.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One row of {@code nutrition.water_entry} (FR-13). */
@Entity
@Table(name = "water_entry", schema = "nutrition")
class WaterEntryJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    @Column(nullable = false)
    private int ml;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    /** Required by JPA. */
    protected WaterEntryJpaEntity() {
    }

    WaterEntryJpaEntity(UUID id, UUID ownerId, LocalDate logDate, int ml, Instant loggedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.logDate = logDate;
        this.ml = ml;
        this.loggedAt = loggedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    LocalDate getLogDate() {
        return logDate;
    }

    int getMl() {
        return ml;
    }

    Instant getLoggedAt() {
        return loggedAt;
    }
}
