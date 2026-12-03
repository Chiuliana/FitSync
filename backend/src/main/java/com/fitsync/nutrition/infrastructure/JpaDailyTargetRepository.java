package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.domain.BmrFormulaType;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.EnergyExpenditure;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.NutritionTarget;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link DailyTargetRepository} port with JPA and PostgreSQL (FR-12, FR-13). */
@Component
class JpaDailyTargetRepository implements DailyTargetRepository {

    private final DailyTargetJpaRepository jpa;

    JpaDailyTargetRepository(DailyTargetJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DailyTarget> findByOwner(ClientId owner) {
        return jpa.findById(owner.value()).map(JpaDailyTargetRepository::toDomain);
    }

    /** Inserts or replaces by owner: one target per client. */
    @Override
    @Transactional
    public void save(DailyTarget daily) {
        var target = daily.target();
        jpa.save(new DailyTargetJpaEntity(daily.ownerId().value(), daily.formula().name(),
                daily.bodyFatPercent().orElse(null), daily.goal().name(), daily.weightKg(),
                daily.energy().bmrKcal(), daily.energy().tdeeKcal(), target.kcal(), target.proteinG(),
                target.carbsG(), target.fatG(), daily.waterMl(), daily.calculatedAt()));
    }

    private static DailyTarget toDomain(DailyTargetJpaEntity row) {
        var formula = BmrFormulaType.valueOf(row.getFormula());
        var goal = Goal.valueOf(row.getGoal());
        return DailyTarget.reconstitute(new ClientId(row.getOwnerId()), formula, row.getBodyFatPercent(),
                row.getWeightKg(), new EnergyExpenditure(formula, row.getBmrKcal(), row.getTdeeKcal()),
                new NutritionTarget(goal, formula, row.getKcal(), row.getProteinG(), row.getCarbsG(), row.getFatG()),
                row.getWaterMl(), row.getCalculatedAt());
    }
}
