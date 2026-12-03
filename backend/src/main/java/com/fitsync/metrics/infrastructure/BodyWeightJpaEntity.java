package com.fitsync.metrics.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One row of {@code metrics.body_weight} (FR-14). */
@Entity
@Table(name = "body_weight", schema = "metrics")
class BodyWeightJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "weigh_in_date", nullable = false)
    private LocalDate weighInDate;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal kg;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    /** Required by JPA. */
    protected BodyWeightJpaEntity() {
    }

    BodyWeightJpaEntity(UUID id, UUID ownerId, LocalDate weighInDate, BigDecimal kg, Instant loggedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.weighInDate = weighInDate;
        this.kg = kg;
        this.loggedAt = loggedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    LocalDate getWeighInDate() {
        return weighInDate;
    }

    BigDecimal getKg() {
        return kg;
    }

    Instant getLoggedAt() {
        return loggedAt;
    }
}
