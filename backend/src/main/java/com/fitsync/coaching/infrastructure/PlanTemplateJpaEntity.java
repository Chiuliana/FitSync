package com.fitsync.coaching.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One row of {@code coaching.plan_template}, with its weeks (FR-16). */
@Entity
@Table(name = "plan_template", schema = "coaching")
class PlanTemplateJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "template_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    private List<PlanWeekJpaEntity> weeks = new ArrayList<>();

    /** Required by JPA. */
    protected PlanTemplateJpaEntity() {
    }

    PlanTemplateJpaEntity(UUID id, UUID ownerId, String name, Instant createdAt, List<PlanWeekJpaEntity> weeks) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.createdAt = createdAt;
        this.weeks = new ArrayList<>(weeks);
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    String getName() {
        return name;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    List<PlanWeekJpaEntity> getWeeks() {
        return weeks;
    }
}
