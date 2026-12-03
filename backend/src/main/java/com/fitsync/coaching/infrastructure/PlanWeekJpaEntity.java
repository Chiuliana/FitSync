package com.fitsync.coaching.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One row of {@code coaching.plan_week}, with its days (FR-16). */
@Entity
@Table(name = "plan_week", schema = "coaching")
class PlanWeekJpaEntity {

    @Id
    private UUID id;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "week_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    private List<PlanDayJpaEntity> days = new ArrayList<>();

    /** Required by JPA. */
    protected PlanWeekJpaEntity() {
    }

    PlanWeekJpaEntity(UUID id, List<PlanDayJpaEntity> days) {
        this.id = id;
        this.days = new ArrayList<>(days);
    }

    UUID getId() {
        return id;
    }

    List<PlanDayJpaEntity> getDays() {
        return days;
    }
}
