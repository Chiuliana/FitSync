package com.fitsync.coaching.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateId;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-16: creating and reading a coach's plan templates. */
class PlanTemplateHandlersTest {

    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID BENCH = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryTemplates templates = new InMemoryTemplates();
    private final Set<UUID> catalogue = Set.of(SQUAT, BENCH);
    private final CreatePlanTemplateHandler create = new CreatePlanTemplateHandler(templates, ids -> {
        Set<ExerciseId> unknown = new LinkedHashSet<>();
        ids.stream().filter(id -> !catalogue.contains(id.value())).forEach(unknown::add);
        return unknown;
    }, CLOCK);
    private final GetPlanTemplateHandler get = new GetPlanTemplateHandler(templates);

    @Test
    void createsTheWholeTreeFromTheRequest() {
        var created = create.handle(command("Beginner full body",
                week(day("Full body A", exercise(SQUAT, 3, 5, null), exercise(BENCH, 3, 8, 12))),
                week(day("Full body A", exercise(SQUAT, 4, 5, null))))).orElseThrow();

        assertThat(created.name()).isEqualTo("Beginner full body");
        assertThat(created.createdAt()).isEqualTo(CLOCK.instant());
        assertThat(created.weeks()).extracting(PlanTemplateView.WeekView::number).containsExactly(1, 2);
        var bench = created.weeks().getFirst().days().getFirst().exercises().getLast();
        assertThat(bench.exerciseId()).isEqualTo(BENCH);
        assertThat(List.of(bench.sets(), bench.minReps(), bench.maxReps())).containsExactly(3, 8, 12);
        var squat = created.weeks().getFirst().days().getFirst().exercises().getFirst();
        assertThat(List.of(squat.minReps(), squat.maxReps())).containsExactly(5, 5);    // fixed reps
        assertThat(get.handle(new GetPlanTemplateQuery(MARIA, created.id())).orElseThrow()).isEqualTo(created);
    }

    @Test
    void refusesWhatTheCoachGotWrongAndSavesNothing() {
        assertRefused(command("Plan", week(day("Push", exercise(UUID.randomUUID(), 3, 5, null)))),
                CoachingErrors.EXERCISE_UNKNOWN);
        assertRefused(command("Plan", week(day("Push", exercise(null, 3, 5, null)))), CoachingErrors.EXERCISE_UNKNOWN);
        assertRefused(command("Plan", week(day("Push", exercise(BENCH, 3, 12, 8)))),
                CoachingErrors.PRESCRIPTION_INVALID);
        assertRefused(command("Plan", week(day("Push"))), CoachingErrors.EXERCISES_INVALID);
        assertRefused(command("Plan", new CreatePlanTemplateCommand.Week(null)), CoachingErrors.DAYS_INVALID);
        assertRefused(new CreatePlanTemplateCommand(MARIA, "Plan", null), CoachingErrors.WEEKS_INVALID);
        assertRefused(new CreatePlanTemplateCommand(MARIA, "Plan", Arrays.asList(
                (CreatePlanTemplateCommand.Week) null)), CoachingErrors.DAYS_INVALID);
        assertRefused(command(" ", week(day("Push", exercise(BENCH, 3, 5, null)))),
                CoachingErrors.TEMPLATE_NAME_INVALID);

        assertThat(templates.saved).isEmpty();
    }

    @Test
    void aCoachSeesOnlyTheirOwnTemplatesByName() {
        var strength = create.handle(command("Strength", week(day("A", exercise(SQUAT, 5, 5, null))))).orElseThrow();
        create.handle(command("Hypertrophy", week(day("A", exercise(BENCH, 3, 8, 12)), day("B",
                exercise(SQUAT, 3, 8, 12))), week(day("A", exercise(BENCH, 3, 8, 12)))));

        assertThat(get.list(MARIA)).extracting(PlanTemplateSummary::name, PlanTemplateSummary::weeks)
                .containsExactly(tuple("Hypertrophy", 2),
                        tuple("Strength", 1));
        assertThat(get.list(UUID.randomUUID())).isEmpty();
        assertThat(get.handle(new GetPlanTemplateQuery(UUID.randomUUID(), strength.id())))
                .isEqualTo(Result.failure(CoachingErrors.TEMPLATE_NOT_FOUND));        // another coach
        assertThat(get.handle(new GetPlanTemplateQuery(MARIA, UUID.randomUUID())))
                .isEqualTo(Result.failure(CoachingErrors.TEMPLATE_NOT_FOUND));
    }

    private void assertRefused(CreatePlanTemplateCommand command, DomainError error) {
        assertThat(create.handle(command)).isEqualTo(Result.failure(error));
    }

    private static CreatePlanTemplateCommand command(String name, CreatePlanTemplateCommand.Week... weeks) {
        return new CreatePlanTemplateCommand(MARIA, name, List.of(weeks));
    }

    private static CreatePlanTemplateCommand.Week week(CreatePlanTemplateCommand.Day... days) {
        return new CreatePlanTemplateCommand.Week(List.of(days));
    }

    private static CreatePlanTemplateCommand.Day day(String name, CreatePlanTemplateCommand.Exercise... exercises) {
        return new CreatePlanTemplateCommand.Day(name, List.of(exercises));
    }

    private static CreatePlanTemplateCommand.Exercise exercise(UUID id, int sets, int minReps, Integer maxReps) {
        return new CreatePlanTemplateCommand.Exercise(id, sets, minReps, maxReps);
    }

    private static final class InMemoryTemplates implements PlanTemplateRepository {
        final List<PlanTemplate> saved = new ArrayList<>();

        @Override
        public void add(PlanTemplate template) {
            saved.add(template);
        }

        @Override
        public Optional<PlanTemplate> findById(PlanTemplateId id) {
            return saved.stream().filter(template -> template.id().equals(id)).findFirst();
        }

        @Override
        public List<PlanTemplate> findByOwner(CoachId owner) {
            return saved.stream().filter(template -> template.isOwnedBy(owner))
                    .sorted(Comparator.comparing(PlanTemplate::name)).toList();
        }
    }
}
