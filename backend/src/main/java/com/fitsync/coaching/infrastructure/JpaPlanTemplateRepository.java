package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanDayId;
import com.fitsync.coaching.domain.PlanExerciseId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateId;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.PlanWeekId;
import com.fitsync.coaching.domain.Prescription;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adapter: implements the domain's {@link PlanTemplateRepository} port with JPA and PostgreSQL (FR-16). A loaded
 * template is rebuilt with {@link PlanTemplate#builder} (Builder, pattern 1), which keeps every stored id; the mapper
 * acts as the builder's director, as {@code WorkoutSessionMapper} does in Training.
 */
@Component
class JpaPlanTemplateRepository implements PlanTemplateRepository {

    private final PlanTemplateJpaRepository jpa;

    JpaPlanTemplateRepository(PlanTemplateJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void add(PlanTemplate template) {
        var weeks = template.weeks().stream().map(week -> new PlanWeekJpaEntity(week.id().value(),
                week.days().stream().map(day -> new PlanDayJpaEntity(day.id().value(), day.name(),
                        day.exercises().stream().map(exercise -> new PlanExerciseJpaEntity(exercise.id().value(),
                                exercise.exerciseId().value(), exercise.prescription().sets(),
                                exercise.prescription().minReps(), exercise.prescription().maxReps())).toList()))
                        .toList())).toList();
        jpa.save(new PlanTemplateJpaEntity(template.id().value(), template.ownerId().value(), template.name(),
                template.createdAt(), template.copiedFrom().map(PlanTemplateId::value).orElse(null), weeks));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanTemplate> findById(PlanTemplateId id) {
        return jpa.findById(id.value()).map(JpaPlanTemplateRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanTemplate> findByOwner(CoachId owner) {
        return jpa.findByOwnerIdAndCopiedFromIsNullOrderByNameAsc(owner.value()).stream().map(JpaPlanTemplateRepository::toDomain)
                .toList();
    }

    private static PlanTemplate toDomain(PlanTemplateJpaEntity row) {
        var builder = PlanTemplate.builder(new CoachId(row.getOwnerId()), row.getName(), row.getCreatedAt())
                .id(new PlanTemplateId(row.getId()));
        if (row.getCopiedFrom() != null) {
            builder.copiedFrom(new PlanTemplateId(row.getCopiedFrom()));
        }
        for (var week : row.getWeeks()) {
            builder.week(new PlanWeekId(week.getId()));
            for (var day : week.getDays()) {
                builder.day(new PlanDayId(day.getId()), day.getName());
                for (var exercise : day.getExercises()) {
                    builder.exercise(new PlanExerciseId(exercise.getId()), new ExerciseId(exercise.getExerciseId()),
                            new Prescription(exercise.getSets(), exercise.getMinReps(), exercise.getMaxReps()));
                }
            }
        }
        // stored rows passed the same checks when the template was created
        return builder.build().orElseThrow();
    }
}
